package `in`.evorez.executing.data.backup

import android.content.Context
import `in`.evorez.executing.R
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

object BackupManager {

    private const val RESTORE_JOURNAL_FILE_NAME = "executing_pending_restore.json"
    private const val DELETION_JOURNAL_FILE_NAME = "executing_pending_deletion.json"
    private const val RESTORE_STAGING_PREFIX = "restore_stage_"
    const val MAX_BACKUP_BYTES: Long = 25L * 1024L * 1024L
    const val MAX_VOICE_BACKUP_BYTES: Long = VoiceJournalStorage.MAX_BACKUP_AUDIO_TOTAL_BYTES
    private val MAX_ENCODED_SINGLE_AUDIO_CHARS: Int = (((MAX_VOICE_BACKUP_BYTES + 2L) / 3L) * 4L).toInt()
    const val MAX_ENCRYPTED_BACKUP_BYTES: Long = PortableEncryptedBackupEngine.MAX_ENCRYPTED_BACKUP_FILE_BYTES
    private val MIN_PLAUSIBLE_WATERMARK_DATE: LocalDate = LocalDate.of(2020, 1, 1)
    private val JOURNAL_CRYPTO_CONTEXT = SelectiveCryptoContext("backup_journal", "pending_restore", "v1")
    private val backupLifecycleMutex = Mutex()

    fun defaultRestoreJournalFile(context: Context): File =
        File(context.noBackupFilesDir, RESTORE_JOURNAL_FILE_NAME)

    fun pendingDeletionFileFor(restoreJournalFile: File): File =
        File(restoreJournalFile.parentFile, DELETION_JOURNAL_FILE_NAME)

    /**
     * Reads UTF-8 backup text from [input] while enforcing a strict actual-byte ceiling,
     * independent of missing or spoofed file-size metadata.
     */
    fun readBoundedBackupUtf8(
        input: InputStream,
        maxBytes: Long = MAX_ENCRYPTED_BACKUP_BYTES
    ): Result<String> = runCatching {
        val buffer = ByteArray(16 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException(
                    "Backup file exceeds the ${maxBytes / (1024L * 1024L)} MB safety limit."
                )
            }
            out.write(buffer, 0, read)
        }
        if (total == 0L) {
            throw IllegalArgumentException("The selected file is empty.")
        }
        out.toString(Charsets.UTF_8.name())
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val canonicalJson = Json {
        prettyPrint = false
        // Backups produced before per-account isolation carry an `accountId` key that is now a
        // @Transient local column; it is skipped on read instead of failing the restore.
        // Integrity is still proven by the checksum over the canonical JSON.
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun inspectBackupFormat(rawText: String): BackupInputFormat {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return BackupInputFormat.UNKNOWN
        if (PortableEncryptedBackupEngine.isPortableEncryptedBackup(trimmed)) {
            return BackupInputFormat.ENCRYPTED_PORTABLE
        }
        // swallow-ok: format sniffing only; a parse failure means 'not plaintext JSON' and the caller continues to the encrypted check
        val obj = runCatching { json.parseToJsonElement(trimmed) as? JsonObject }.getOrNull()
        if (obj != null && obj["app"]?.jsonPrimitive?.contentOrNull == "EXECUTING") {
            return BackupInputFormat.PLAINTEXT_JSON
        }
        return BackupInputFormat.UNKNOWN
    }

    suspend fun createBackupJson(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector(),
        includeVoiceAudio: Boolean = false,
        context: Context? = null
    ): String {
        val currentSettings = prefs.getSnapshot()
        val diaryCfg = currentSettings.diaryV1
        val attachments = db.voiceJournalDao().getAllAttachments()
        val effectiveIncludeVoice = includeVoiceAudio || diaryCfg.includeVoiceInBackup
        val voiceAssets = if (effectiveIncludeVoice && context != null) {
            val map = linkedMapOf<String, String>()
            var totalAudioBytes = 0L
            for (att in attachments) {
                val safeRel = att.relativePath.takeIf { VoiceJournalStorage.isSafeRelativePath(it) } ?: continue
                val bytes = VoiceJournalStorage.readAudioBytes(context, att) ?: continue
                if (totalAudioBytes + bytes.size > MAX_VOICE_BACKUP_BYTES) continue
                totalAudioBytes += bytes.size
                map[safeRel] = Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
            map
        } else {
            emptyMap()
        }

        val diaryNotebooks = db.diaryDao().getAllNotebooks()
        val diaryEntryMeta = db.diaryDao().getAllEntryMeta()
        val diaryAttachments = db.diaryDao().getAllAttachments()
        val diaryDecorations = db.diaryDao().getAllDecorations()
        val diarySketches = if (diaryCfg.includeSketchesInBackup) db.diaryDao().getAllSketches() else emptyList()
        val diaryBookmarks = if (diaryCfg.includeJournalTextInBackup) db.diaryDao().getAllBookmarks() else emptyList()
        val diaryTemplates = db.diaryDao().getAllTemplates()
        val diaryDrafts = if (diaryCfg.includeJournalTextInBackup) db.diaryDao().getAllDrafts() else emptyList()

        val diaryMediaAssets = if (context != null && (diaryCfg.includePhotosInBackup || diaryCfg.includeCustomCoversInBackup)) {
            val map = linkedMapOf<String, String>()
            var totalMediaBytes = 0L
            if (diaryCfg.includeCustomCoversInBackup) {
                for (nb in diaryNotebooks) {
                    val rel = nb.customCoverPath
                    if (`in`.evorez.executing.platform.journal.DiaryMediaStorage.isSafeRelativePath(rel)) {
                        val b64 = `in`.evorez.executing.platform.journal.DiaryMediaStorage.exportMediaForBackupBase64(context, rel) ?: continue
                        val approx = (b64.length.toLong() * 3L) / 4L
                        if (totalMediaBytes + approx <= `in`.evorez.executing.platform.journal.DiaryMediaStorage.MAX_BACKUP_MEDIA_TOTAL_BYTES) {
                            totalMediaBytes += approx
                            map[rel] = b64
                        }
                    }
                }
            }
            if (diaryCfg.includePhotosInBackup) {
                for (att in diaryAttachments) {
                    val rel = att.relativePath
                    if (`in`.evorez.executing.platform.journal.DiaryMediaStorage.isSafeRelativePath(rel)) {
                        val b64 = `in`.evorez.executing.platform.journal.DiaryMediaStorage.exportMediaForBackupBase64(
                            context = context,
                            relativePath = rel,
                            isEncryptedFile = att.isEncryptedFile
                        ) ?: continue
                        val approx = (b64.length.toLong() * 3L) / 4L
                        if (totalMediaBytes + approx <= `in`.evorez.executing.platform.journal.DiaryMediaStorage.MAX_BACKUP_MEDIA_TOTAL_BYTES) {
                            totalMediaBytes += approx
                            map[rel] = b64
                        }
                    }
                }
            }
            map
        } else {
            emptyMap()
        }

        val rawBody = BackupDataBody(
            goals = db.goalDao().getAllGoals(),
            milestones = db.goalDao().getAllMilestones(),
            habits = db.habitDao().getAllHabits(),
            habitLogs = db.habitLogDao().getAllLogs(),
            routines = db.routineDao().getAllRoutines(),
            routineCrossRefs = db.routineDao().getAllCrossRefs(),
            tasks = db.taskDao().getAllTasks(),
            plannerBlocks = db.plannerBlockDao().getAllBlocks(),
            journalEntries = if (diaryCfg.includeJournalTextInBackup) db.journalDao().getAllEntries() else emptyList(),
            personalTrackers = db.personalTrackerDao().getAllTrackers(),
            trackerLogs = db.personalTrackerDao().getAllTrackerLogs(),
            focusSessions = db.focusSessionDao().getAllSessions(),
            customTemplates = db.customTemplateDao().getAllTemplates(),
            reviewRecords = db.reviewRecordDao().getAllReviews(),
            rewards = db.rewardDao().getAllRewards(),
            inboxItems = db.inboxDao().getAllItems(),
            timetableBatches = db.timetableDao().getAllBatches(),
            timetableEntries = db.timetableDao().getAllEntries(),
            timetableOverrides = db.timetableDao().getAllOverrides(),
            voiceJournalAttachments = attachments,
            commitmentChallenges = db.commitmentChallengeDao().getAllChallenges(),
            guidedProgramEnrollments = db.guidedProgramDao().getAllEnrollments(),
            rewardLedgerEntries = db.rewardLedgerDao().getAllEntries(),
            bookReadingStates = db.libraryDao().getAllReadingStates(),
            bookHighlights = db.libraryDao().getAllHighlights(),
            bookBookmarks = db.libraryDao().getAllBookmarks(),
            bookReadingSessions = db.libraryDao().getAllReadingSessions(),
            bookAppliedActions = db.libraryDao().getAllAppliedActions(),
            diaryNotebooks = diaryNotebooks,
            diaryEntryMeta = if (diaryCfg.includeJournalTextInBackup) diaryEntryMeta else emptyList(),
            diaryAttachments = diaryAttachments,
            diaryDecorations = diaryDecorations,
            diarySketches = diarySketches,
            diaryBookmarks = diaryBookmarks,
            diaryTemplates = diaryTemplates,
            diaryDrafts = diaryDrafts,
            diaryMediaAssets = diaryMediaAssets,
            voiceAudioAssets = voiceAssets,
            settings = currentSettings.copy(
                profilePhotoPath = "",
                cloudSyncUri = "",
                markdownExportUri = "",
                lastForegroundVisitEpochMs = 0L,
                welcomeBackPromptedInactivityKey = "",
                guidedRoutineStateJson = "",
                missedQuietRemindersJson = "",
                dailyQuoteRefreshOffset = 0,
                dailyQuoteRefreshDateIso = "",
                cloudAccountV1 = `in`.evorez.executing.domain.model.CloudAccountExtensionSettings()
            )
        )
        // Always export readable logical records — never leak device-bound Keystore ciphertext
        // or unreadable placeholder strings into portable backups.
        val body = fieldProtector.unprotectDataBodyForPortableExport(rawBody)
        val digest = sha256(canonicalJson.encodeToString(body))
        val envelope = BackupEnvelope(
            checksumSha256 = digest,
            // Recorded so a restore preview can honestly state which app build created the file.
            appVersionName = runCatching { `in`.evorez.executing.BuildConfig.VERSION_NAME }.getOrDefault(""),
            data = body
        )
        val pretty = json.encodeToString(envelope)
        if (utf8ByteLength(pretty) <= MAX_BACKUP_BYTES) {
            return pretty
        }
        val compact = canonicalJson.encodeToString(envelope)
        val compactBytes = utf8ByteLength(compact)
        if (compactBytes > MAX_BACKUP_BYTES) {
            throw IllegalStateException(
                "Backup size (${compactBytes / (1024L * 1024L)} MB) exceeds the ${MAX_BACKUP_BYTES / (1024L * 1024L)} MB export/restore safety limit. Archive or remove old records before exporting."
            )
        }
        return compact
    }

    /**
     * Creates a portable password-encrypted backup (`EXECUTING_PORTABLE_BACKUP` v1).
     * Zeros [passwordChars] upon completion.
     */
    suspend fun createEncryptedBackup(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        passwordChars: CharArray,
        iterations: Int = PortableEncryptedBackupEngine.DEFAULT_PBKDF2_ITERATIONS,
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector(),
        includeVoiceAudio: Boolean = false,
        context: Context? = null
    ): String {
        return try {
            val plainJson = createBackupJson(
                db = db,
                prefs = prefs,
                fieldProtector = fieldProtector,
                includeVoiceAudio = includeVoiceAudio,
                context = context
            )
            PortableEncryptedBackupEngine.encrypt(
                plaintextJson = plainJson,
                passwordChars = passwordChars,
                iterations = iterations
            )
        } finally {
            passwordChars.fill('\u0000')
        }
    }

    /**
     * Authenticates and decrypts a portable encrypted backup, then validates the inner payload
     * and generates a [BackupPreview] without modifying any local database or preferences.
     * Zeros [passwordChars] upon completion.
     */
    fun validateAndDecryptEncryptedBackup(
        rawEnvelopeText: String,
        passwordChars: CharArray,
        referenceDate: LocalDate = LocalDate.now()
    ): Result<BackupValidationResult.Valid> {
        return try {
            val decrypted = PortableEncryptedBackupEngine.decrypt(rawEnvelopeText, passwordChars)
            val result = decrypted.getOrElse { return Result.failure(it) }
            when (val validation = validateAndPreview(result.plaintextJson, referenceDate)) {
                is BackupValidationResult.Invalid -> Result.failure(IllegalArgumentException(validation.reason))
                is BackupValidationResult.Valid -> Result.success(
                    validation.copy(
                        preview = validation.preview.copy(
                            isEncryptedPortable = true,
                            kdfIterations = result.envelope.kdfIterations
                        )
                    )
                )
            }
        } finally {
            passwordChars.fill('\u0000')
        }
    }

    suspend fun restoreFromEncryptedBackup(
        rawEnvelopeText: String,
        passwordChars: CharArray,
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        journalFile: File? = null,
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector(),
        journalCryptoEngine: SelectiveCryptoEngine? = defaultJournalCryptoEngineOrNull(),
        onAfterDbCommit: suspend () -> Unit = {},
        onAfterJournalPhaseFlip: suspend () -> Unit = {},
        onReplaceSettings: suspend (AppSettings) -> Unit = { prefs.replaceAll(it) },
        context: Context? = null,
        mode: RestoreMode = RestoreMode.REPLACE
    ): Result<BackupPreview> {
        return try {
            val decrypted = PortableEncryptedBackupEngine.decrypt(rawEnvelopeText, passwordChars)
            val dec = decrypted.getOrElse { return Result.failure(it) }
            restoreFromJson(
                rawJson = dec.plaintextJson,
                db = db,
                prefs = prefs,
                journalFile = journalFile,
                fieldProtector = fieldProtector,
                journalCryptoEngine = journalCryptoEngine,
                onAfterDbCommit = onAfterDbCommit,
                onAfterJournalPhaseFlip = onAfterJournalPhaseFlip,
                onReplaceSettings = onReplaceSettings,
                context = context,
                mode = mode
            ).map { preview ->
                preview.copy(
                    isEncryptedPortable = true,
                    kdfIterations = dec.envelope.kdfIterations
                )
            }
        } finally {
            passwordChars.fill('\u0000')
        }
    }

    private fun utf8ByteLength(text: String): Long {
        var bytes = 0L
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                ch.code < 0x80 -> bytes += 1L
                ch.code < 0x800 -> bytes += 2L
                Character.isHighSurrogate(ch) && i + 1 < text.length && Character.isLowSurrogate(text[i + 1]) -> {
                    bytes += 4L
                    i++
                }
                else -> bytes += 3L
            }
            i++
        }
        return bytes
    }

    private fun reject(reason: String): BackupValidationResult.Invalid {
        // Diagnostics: every rejected file is logged once, with its human-readable reason.
        // android.util.Log is not available in plain JVM unit tests; diagnostics must never throw.
        runCatching { Log.w("BackupManager", "restore rejected (no data touched): $reason") }
        return BackupValidationResult.Invalid(reason)
    }

    fun validateAndPreview(
        rawJson: String,
        referenceDate: LocalDate = LocalDate.now()
    ): BackupValidationResult {
        if (rawJson.isBlank()) {
            return reject("The selected file is empty.")
        }
        if (rawJson.length.toLong() > MAX_BACKUP_BYTES || utf8ByteLength(rawJson) > MAX_BACKUP_BYTES) {
            return reject(
                "Backup file exceeds the ${MAX_BACKUP_BYTES / (1024L * 1024L)} MB safety limit."
            )
        }

        // swallow-ok: the getOrElse branch already returns a user-visible reject() with the parse error
        val rootObj = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }
            .getOrElse { err ->
                return reject("Invalid backup format: ${err.message ?: "malformed JSON"}")
            }
            ?: return reject("Invalid backup format: root element must be a JSON object.")

        val appName = rootObj["app"]?.jsonPrimitive?.contentOrNull
        if (appName != "EXECUTING") {
            return reject("This file is not an EXECUTING backup.")
        }
        val schemaVersion = rootObj["schemaVersion"]?.jsonPrimitive?.intOrNull
            ?: return reject("Invalid backup format: missing schemaVersion.")
        if (schemaVersion < 1 || schemaVersion > BackupEnvelope.CURRENT_SCHEMA_VERSION) {
            return reject("Unsupported backup schema version: $schemaVersion.")
        }
        val checksumSha256 = rootObj["checksumSha256"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (checksumSha256.isBlank()) {
            return reject("Backup integrity check failed (missing checksum). Existing data was left untouched.")
        }
        val exportedAtMillis = rootObj["exportedAtMillis"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
        val appVersionName = rootObj["appVersionName"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val vendor = rootObj["vendor"]?.jsonPrimitive?.contentOrNull ?: "EVOREZ LABS"
        val rootDataObj = rootObj["data"] as? JsonObject
            ?: return reject("Invalid backup format: missing data payload.")

        // swallow-ok: null here just means the checksum cannot be recomputed; the mismatch path below rejects explicitly
        val rawDataCompactHash = runCatching {
            sha256(canonicalJson.encodeToString(JsonObject.serializer(), rootDataObj))
        }.getOrNull()
        val rawMatches = rawDataCompactHash != null && rawDataCompactHash.equals(checksumSha256, ignoreCase = true)

        // swallow-ok: the getOrElse branch returns a user-visible reject() with the decode error
        val body = runCatching {
            json.decodeFromJsonElement(BackupDataBody.serializer(), rootDataObj)
        }.getOrElse { err ->
            return reject("Invalid backup format: ${err.message ?: "malformed data"}")
        }

        val checksumMatches = rawMatches ||
            sha256(canonicalJson.encodeToString(body)).equals(checksumSha256, ignoreCase = true)
        if (!checksumMatches) {
            return reject("Backup integrity check failed (checksum mismatch). Existing data was left untouched.")
        }

        val envelope = BackupEnvelope(
            app = appName,
            vendor = vendor,
            schemaVersion = schemaVersion,
            exportedAtMillis = exportedAtMillis,
            appVersionName = appVersionName,
            checksumSha256 = checksumSha256,
            data = body
        )

        val d = body
        if (hasDuplicateNonZeroIds(d.habits.map { it.id })) {
            return reject("Backup data is corrupted (duplicate habit IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.personalTrackers.map { it.id })) {
            return reject("Backup data is corrupted (duplicate tracker IDs). Existing data was left untouched.")
        }
        val trackerKeys = d.personalTrackers.map { it.key.trim() }
        if (trackerKeys.any { it.isEmpty() } || trackerKeys.size != trackerKeys.distinct().size) {
            return reject("Backup data is corrupted (invalid or duplicate tracker keys). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.goals.map { it.id })) {
            return reject("Backup data is corrupted (duplicate goal IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.routines.map { it.id })) {
            return reject("Backup data is corrupted (duplicate routine IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.tasks.map { it.id })) {
            return reject("Backup data is corrupted (duplicate task IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.plannerBlocks.map { it.id })) {
            return reject("Backup data is corrupted (duplicate planner block IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.focusSessions.map { it.id })) {
            return reject("Backup data is corrupted (duplicate focus session IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.inboxItems.map { it.id })) {
            return reject("Backup data is corrupted (duplicate inbox item IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.timetableBatches.map { it.id })) {
            return reject("Backup data is corrupted (duplicate timetable batch IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.timetableEntries.map { it.id })) {
            return reject("Backup data is corrupted (duplicate timetable entry IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.voiceJournalAttachments.map { it.id })) {
            return reject("Backup data is corrupted (duplicate voice note IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.commitmentChallenges.map { it.id })) {
            return reject("Backup data is corrupted (duplicate commitment IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.guidedProgramEnrollments.map { it.id })) {
            return reject("Backup data is corrupted (duplicate guided program IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.bookHighlights.map { it.id })) {
            return reject("Backup data is corrupted (duplicate book highlight IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.bookBookmarks.map { it.id })) {
            return reject("Backup data is corrupted (duplicate book bookmark IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.bookReadingSessions.map { it.id })) {
            return reject("Backup data is corrupted (duplicate reading session IDs). Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.bookAppliedActions.map { it.id })) {
            return reject("Backup data is corrupted (duplicate book action IDs). Existing data was left untouched.")
        }
        val bookStateIds = d.bookReadingStates.map { it.bookId.trim() }
        if (bookStateIds.any { it.isEmpty() } || bookStateIds.size != bookStateIds.distinct().size) {
            return reject("Backup data is corrupted (invalid or duplicate book state IDs). Existing data was left untouched.")
        }
        if (d.voiceJournalAttachments.any { !VoiceJournalStorage.isSafeRelativePath(it.relativePath) }) {
            return reject("Backup data contains an unsafe voice note path. Existing data was left untouched.")
        }
        if (d.voiceAudioAssets.any { (relPath, encoded) ->
                !VoiceJournalStorage.isSafeRelativePath(relPath) || encoded.length > MAX_ENCODED_SINGLE_AUDIO_CHARS
            }
        ) {
            return reject("Backup audio asset exceeds safety bounds or uses an invalid path. Existing data was left untouched.")
        }
        val estimatedVoiceAudioBytes = d.voiceAudioAssets.values.sumOf { ((it.length.toLong() * 3L) / 4L) }
        if (estimatedVoiceAudioBytes > MAX_VOICE_BACKUP_BYTES + 1024L) {
            return reject("Bundled voice audio exceeds the ${MAX_VOICE_BACKUP_BYTES / (1024L * 1024L)} MB safety cap. Existing data was left untouched.")
        }
        if (hasDuplicateNonZeroIds(d.diaryNotebooks.map { it.id }) ||
            hasDuplicateNonZeroIds(d.diaryAttachments.map { it.id }) ||
            hasDuplicateNonZeroIds(d.diaryDecorations.map { it.id }) ||
            hasDuplicateNonZeroIds(d.diarySketches.map { it.id }) ||
            hasDuplicateNonZeroIds(d.diaryBookmarks.map { it.id })
        ) {
            return reject("Backup data is corrupted (duplicate diary record IDs). Existing data was left untouched.")
        }
        if (d.diaryAttachments.any { !`in`.evorez.executing.platform.journal.DiaryMediaStorage.isSafeRelativePath(it.relativePath) }) {
            return reject("Backup data contains an unsafe diary photo path. Existing data was left untouched.")
        }
        if (d.diaryMediaAssets.any { (relPath, encoded) ->
                !`in`.evorez.executing.platform.journal.DiaryMediaStorage.isSafeRelativePath(relPath) ||
                    encoded.length > ((`in`.evorez.executing.platform.journal.DiaryMediaStorage.MAX_SINGLE_MEDIA_BYTES * 4L) / 3L) + 1024L
            }
        ) {
            return reject("Backup diary media asset exceeds safety bounds or uses an invalid path. Existing data was left untouched.")
        }
        val estimatedDiaryMediaBytes = d.diaryMediaAssets.values.sumOf { ((it.length.toLong() * 3L) / 4L) }
        if (estimatedDiaryMediaBytes > `in`.evorez.executing.platform.journal.DiaryMediaStorage.MAX_BACKUP_MEDIA_TOTAL_BYTES + 4096L) {
            return reject("Bundled diary media exceeds the safety cap. Existing data was left untouched.")
        }
        if (d.habitLogs.any { !isValidIsoDate(it.dateIso) } ||
            d.trackerLogs.any { !isValidIsoDate(it.dateIso) } ||
            d.tasks.any { !isValidIsoDate(it.dateIso) } ||
            d.plannerBlocks.any { !isValidIsoDate(it.dateIso) } ||
            d.journalEntries.any { !isValidIsoDate(it.dateIso) } ||
            d.voiceJournalAttachments.any { !isValidIsoDate(it.dateIso) } ||
            d.commitmentChallenges.any { !isValidIsoDate(it.missedDateIso) } ||
            d.guidedProgramEnrollments.any { !isValidIsoDate(it.startDateIso) } ||
            d.rewardLedgerEntries.any { !isValidIsoDate(it.dateIso) } ||
            d.bookReadingSessions.any { !isValidIsoDate(it.dateIso) } ||
            d.focusSessions.any { !isValidIsoDate(it.dateIso) } ||
            d.timetableBatches.any { !isValidIsoDate(it.startDateIso) || (!it.endDateIso.isNullOrBlank() && !isValidIsoDate(it.endDateIso)) } ||
            d.timetableEntries.any { !isValidIsoDate(it.effectiveFromDateIso) || (!it.effectiveUntilDateIso.isNullOrBlank() && !isValidIsoDate(it.effectiveUntilDateIso)) } ||
            d.timetableOverrides.any { !isValidIsoDate(it.dateIso) } ||
            d.habits.any { !isValidIsoDate(it.startDateIso) || (!it.endDateIso.isNullOrBlank() && !isValidIsoDate(it.endDateIso)) }
        ) {
            return reject("Backup data is corrupted (invalid or missing date). Existing data was left untouched.")
        }
        val rawWatermark = d.settings.streakHighestObservedDateIso.trim()
        if (rawWatermark.isNotEmpty()) {
            // swallow-ok: an unparseable watermark is rejected right below with a corrupt-data message
            val parsedWatermark = runCatching { LocalDate.parse(rawWatermark) }.getOrNull()
                ?: return reject("Backup data is corrupted (invalid watermark date). Existing data was left untouched.")
            if (parsedWatermark.isBefore(MIN_PLAUSIBLE_WATERMARK_DATE) || parsedWatermark.isAfter(referenceDate.plusDays(1))) {
                return reject("Backup data contains an implausible watermark date. Existing data was left untouched.")
            }
        }
        val hasInvalidNumbers = d.habits.any { !it.targetValue.isFinite() || it.targetValue < 0.0 } ||
            d.habitLogs.any { !it.recordedValue.isFinite() || it.recordedValue < 0.0 } ||
            d.personalTrackers.any {
                !it.minScale.isFinite() || !it.maxScale.isFinite() || !it.step.isFinite() ||
                    (it.dailyTarget != null && !it.dailyTarget.isFinite())
            } ||
            d.trackerLogs.any { !it.value.isFinite() || it.value < 0.0 } ||
            d.goals.any { !it.currentValue.isFinite() || (it.targetValue != null && !it.targetValue.isFinite()) } ||
            d.bookReadingStates.any { !it.progressPercent.isFinite() || it.progressPercent < 0f || it.totalReadingSeconds < 0L } ||
            d.bookReadingSessions.any { it.durationSeconds < 0L }
        if (hasInvalidNumbers) {
            return reject("Backup data is corrupted (invalid numeric value). Existing data was left untouched.")
        }

        val isLegacyV1 = detectLegacyRoomV1Backup(envelope.schemaVersion, d, rootDataObj)
        val warnings = collectPreviewWarnings(d, isLegacyV1)

        return BackupValidationResult.Valid(
            envelope = envelope,
            preview = BackupPreview(
                schemaVersion = envelope.schemaVersion,
                exportedAtMillis = envelope.exportedAtMillis,
                appVersionName = envelope.appVersionName,
                habitCount = d.habits.size,
                habitLogCount = d.habitLogs.size,
                goalCount = d.goals.size,
                taskCount = d.tasks.size,
                blockCount = d.plannerBlocks.size,
                journalCount = d.journalEntries.size,
                focusSessionCount = d.focusSessions.size,
                routineCount = d.routines.size,
                inboxCount = d.inboxItems.size,
                timetableBatchCount = d.timetableBatches.size,
                timetableEntryCount = d.timetableEntries.size,
                voiceAttachmentCount = d.voiceJournalAttachments.size,
                voiceAudioClipCount = d.voiceAudioAssets.size,
                voiceAudioBytes = estimatedVoiceAudioBytes,
                bookReadingStateCount = d.bookReadingStates.size,
                bookHighlightCount = d.bookHighlights.size,
                bookBookmarkCount = d.bookBookmarks.size,
                diaryNotebookCount = d.diaryNotebooks.size,
                diaryPhotoCount = d.diaryAttachments.size,
                diarySketchCount = d.diarySketches.size,
                diaryMediaAssetCount = d.diaryMediaAssets.size,
                diaryMediaBytes = estimatedDiaryMediaBytes,
                isLegacyV1Migration = isLegacyV1,
                warnings = warnings
            )
        )
    }

    private fun isValidIsoDate(raw: String): Boolean {
        if (raw.isBlank()) return false
        return runCatching { LocalDate.parse(raw.trim()) }.isSuccess
    }

    suspend fun restoreFromJson(
        rawJson: String,
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        journalFile: File? = null,
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector(),
        journalCryptoEngine: SelectiveCryptoEngine? = defaultJournalCryptoEngineOrNull(),
        onAfterDbCommit: suspend () -> Unit = {},
        onAfterJournalPhaseFlip: suspend () -> Unit = {},
        onReplaceSettings: suspend (AppSettings) -> Unit = { prefs.replaceAll(it) },
        context: Context? = null,
        mode: RestoreMode = RestoreMode.REPLACE
    ): Result<BackupPreview> {
        val validation = validateAndPreview(rawJson)
        if (validation is BackupValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.reason))
        }
        val valid = validation as BackupValidationResult.Valid
        val rawLogicalBody = normalizeZeroIdsForLocalRestore(valid.envelope.data)
        // Ensure we re-encrypt portable plaintext using this destination device's own Keystore
        // key when selective encryption is active (never reusing source-device ciphertext).
        val sanitizedSoundBody = rawLogicalBody.copy(
            habits = rawLogicalBody.habits.map { habit ->
                val rawSound = habit.reminderSoundUri.trim()
                val safeSound = when {
                    rawSound.isEmpty() || rawSound == "silent" || rawSound.startsWith("bundled:") -> rawSound
                    rawSound.startsWith("content://") -> rawSound // Verified & safely fallen back at playback via HabitSoundCatalog
                    else -> ""
                }
                if (safeSound == habit.reminderSoundUri) habit else habit.copy(reminderSoundUri = safeSound)
            }
        )
        var body = fieldProtector.protectDataBodyForLocalStorage(sanitizedSoundBody)
        var mergeOutcome: RestoreMergePlanner.Outcome? = null

        // Attachments are written into this staging area first and only moved into the workspace
        // after the database transaction has committed. Leftovers from an interrupted restore are
        // swept here, so a failed restore never leaves media behind.
        val restoreStagingRoot = context?.let { ctx ->
            runCatching {
                ctx.cacheDir.listFiles()
                    ?.filter { it.name.startsWith(RESTORE_STAGING_PREFIX) }
                    ?.forEach { stale -> stale.deleteRecursively() }
                File(ctx.cacheDir, "$RESTORE_STAGING_PREFIX${System.currentTimeMillis()}").apply { mkdirs() }
            }.getOrNull()
        }

        return backupLifecycleMutex.withLock {
            runCatching {
            val existingSettings = prefs.getSnapshot()
            val existingRewards = db.rewardDao().getAllRewards()
            val existingConsumedClaims = existingSettings.consumedRewardClaims +
                existingRewards
                    .filter {
                        it.rewardType == RewardType.TEMPORARY_PREMIUM &&
                            (it.claimedAtMillis != null || it.status in setOf(
                                RewardLifecycleStatus.PENDING_VERIFICATION,
                                RewardLifecycleStatus.ACTIVE,
                                RewardLifecycleStatus.EXPIRED
                            ))
                    }
                    .map { it.rewardId }
            val backupConsumedClaims = body.settings.consumedRewardClaims +
                body.rewards
                    .filter {
                        it.rewardType == RewardType.TEMPORARY_PREMIUM &&
                            (it.claimedAtMillis != null || it.status in setOf(
                                RewardLifecycleStatus.PENDING_VERIFICATION,
                                RewardLifecycleStatus.ACTIVE,
                                RewardLifecycleStatus.EXPIRED
                            ))
                    }
                    .map { it.rewardId }
            val mergedConsumedClaims = (existingConsumedClaims + backupConsumedClaims).toSortedSet()

            val sanitizedRewards = sanitizeRestoredRewards(
                bodyRewards = body.rewards,
                existingRewards = existingRewards,
                existingConsumedClaims = existingConsumedClaims
            )

            val preRestoreSnapshot = BackupDataBody(
                goals = db.goalDao().getAllGoals(),
                milestones = db.goalDao().getAllMilestones(),
                habits = db.habitDao().getAllHabits(),
                habitLogs = db.habitLogDao().getAllLogs(),
                routines = db.routineDao().getAllRoutines(),
                routineCrossRefs = db.routineDao().getAllCrossRefs(),
                tasks = db.taskDao().getAllTasks(),
                plannerBlocks = db.plannerBlockDao().getAllBlocks(),
                journalEntries = db.journalDao().getAllEntries(),
                personalTrackers = db.personalTrackerDao().getAllTrackers(),
                trackerLogs = db.personalTrackerDao().getAllTrackerLogs(),
                focusSessions = db.focusSessionDao().getAllSessions(),
                customTemplates = db.customTemplateDao().getAllTemplates(),
                reviewRecords = db.reviewRecordDao().getAllReviews(),
                rewards = existingRewards,
                inboxItems = db.inboxDao().getAllItems(),
                timetableBatches = db.timetableDao().getAllBatches(),
                timetableEntries = db.timetableDao().getAllEntries(),
                timetableOverrides = db.timetableDao().getAllOverrides(),
                voiceJournalAttachments = db.voiceJournalDao().getAllAttachments(),
                commitmentChallenges = db.commitmentChallengeDao().getAllChallenges(),
                guidedProgramEnrollments = db.guidedProgramDao().getAllEnrollments(),
                rewardLedgerEntries = db.rewardLedgerDao().getAllEntries(),
                bookReadingStates = db.libraryDao().getAllReadingStates(),
                bookHighlights = db.libraryDao().getAllHighlights(),
                bookBookmarks = db.libraryDao().getAllBookmarks(),
                bookReadingSessions = db.libraryDao().getAllReadingSessions(),
                bookAppliedActions = db.libraryDao().getAllAppliedActions(),
                diaryNotebooks = db.diaryDao().getAllNotebooks(),
                diaryEntryMeta = db.diaryDao().getAllEntryMeta(),
                diaryAttachments = db.diaryDao().getAllAttachments(),
                diaryDecorations = db.diaryDao().getAllDecorations(),
                diarySketches = db.diaryDao().getAllSketches(),
                diaryBookmarks = db.diaryDao().getAllBookmarks(),
                diaryTemplates = db.diaryDao().getAllTemplates(),
                diaryDrafts = db.diaryDao().getAllDrafts(),
                settings = existingSettings
            )
            if (mode == RestoreMode.MERGE) {
                // Planning runs on plaintext; the merged union is re-protected for this device.
                val existingPlaintext = fieldProtector.unprotectDataBodyForPortableExport(preRestoreSnapshot)
                val planned = RestoreMergePlanner.merge(existingPlaintext, rawLogicalBody)
                body = fieldProtector.protectDataBodyForLocalStorage(planned.body)
                mergeOutcome = planned
                runCatching {
                    Log.i(
                        "BackupManager",
                        "merge plan: +${planned.addedRecords} added, ${planned.updatedRecords} updated, " +
                            "${planned.duplicateRecords} already present"
                    )
                }
            }

            val sanitizedSettings = sanitizeRestoredSettings(
                body = body,
                existingSettings = existingSettings,
                sanitizedRewards = sanitizedRewards,
                mergedConsumedClaims = mergedConsumedClaims
            )

            if (journalFile != null) {
                writeJournalAtomically(
                    journalFile,
                    PendingRestoreJournal(
                        phase = PendingRestoreJournal.PHASE_PENDING_DB_COMMIT,
                        preRestoreSnapshot = preRestoreSnapshot,
                        targetSettings = sanitizedSettings
                    ),
                    journalCryptoEngine = journalCryptoEngine
                )
            }

            var restoredTaskMapForSkipKeys: Map<Long, Pair<String, Boolean>> = emptyMap()
            var referencedVoicePathsForCleanup: Set<String> = emptySet()
            var referencedDiaryMediaForCleanup: Set<String> = emptySet()
            db.withTransaction {
                db.clearAllTables()

                // Insert parent tables first to satisfy foreign key constraints
                body.goals.forEach { db.goalDao().insertGoal(it) }
                val validGoalIds = db.goalDao().getAllGoals().map { it.id }.toSet()
                val validMilestones = body.milestones.filter { it.goalId in validGoalIds }
                if (validMilestones.isNotEmpty()) db.goalDao().insertMilestones(validMilestones)
                body.personalTrackers.forEach { db.personalTrackerDao().upsertTracker(it) }
                ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
                val validTrackerIds = db.personalTrackerDao().getAllTrackers().map { it.id }.toSet()
                val sanitizedHabits = body.habits.map { h ->
                    h.copy(
                        linkedTrackerId = h.linkedTrackerId?.takeIf { it in validTrackerIds },
                        linkedGoalId = h.linkedGoalId?.takeIf { it in validGoalIds }
                    )
                }
                if (sanitizedHabits.isNotEmpty()) db.habitDao().insertAll(sanitizedHabits)
                val validHabitIds = db.habitDao().getAllHabits().map { it.id }.toSet()
                val validHabitLogs = body.habitLogs.filter { it.habitId in validHabitIds }
                if (validHabitLogs.isNotEmpty()) db.habitLogDao().insertAll(validHabitLogs)
                body.routines.forEach { db.routineDao().insertRoutine(it) }
                val validRoutineIds = db.routineDao().getAllRoutines().map { it.id }.toSet()
                val validCrossRefs = body.routineCrossRefs.filter {
                    it.routineId in validRoutineIds && it.habitId in validHabitIds
                }
                if (validCrossRefs.isNotEmpty()) db.routineDao().insertCrossRefs(validCrossRefs)

                if (valid.preview.isLegacyV1Migration) {
                    // Migrate genuinely legacy Room-v1 blocks/tasks into unified habits
                    val existingHabitsById = db.habitDao().getAllHabits().associateBy { it.id }.toMutableMap()
                    var nextOrder = (existingHabitsById.values.maxOfOrNull { it.sortOrder } ?: -1) + 1
                    rawLogicalBody.plannerBlocks.forEach { block ->
                        val linked = block.linkedHabitId?.let { existingHabitsById[it] }
                        val dur = (block.endMinutes - block.startMinutes).coerceAtLeast(15)
                        val targetId = if (linked != null) {
                            if (linked.startTimeMinutes == null) {
                                val updated = linked.copy(
                                    startTimeMinutes = block.startMinutes,
                                    durationMinutes = dur,
                                    reminderEnabled = block.reminderEnabled || linked.reminderEnabled,
                                    reminderTimeMinutes = if (block.reminderEnabled) block.startMinutes else linked.reminderTimeMinutes,
                                    reminderMode = if (block.reminderEnabled) ReminderMode.NOTIFICATION else linked.reminderMode
                                )
                                db.habitDao().update(updated)
                                existingHabitsById[linked.id] = updated
                            }
                            linked.id
                        } else {
                            val isRec = block.recurrenceMask != 0
                            val rawMigratedHabit = HabitEntity(
                                name = block.title,
                                description = block.notes,
                                category = block.category.ifBlank { "Planning" },
                                scheduleType = if (isRec) ScheduleType.SELECTED_WEEKDAYS else ScheduleType.ONCE,
                                scheduleDaysMask = if (isRec) block.recurrenceMask else 0b1111111,
                                startDateIso = block.dateIso,
                                startTimeMinutes = block.startMinutes,
                                durationMinutes = dur,
                                reminderEnabled = block.reminderEnabled,
                                reminderTimeMinutes = if (block.reminderEnabled) block.startMinutes else null,
                                reminderMode = if (block.reminderEnabled) ReminderMode.NOTIFICATION else ReminderMode.NONE,
                                notes = block.notes,
                                linkedGoalId = block.linkedGoalId?.takeIf { it in validGoalIds },
                                sortOrder = nextOrder++
                            )
                            if (fieldProtector.isEncryptionEnabled) {
                                val newId = db.habitDao().insert(rawMigratedHabit.copy(notes = "", description = ""))
                                db.habitDao().update(fieldProtector.protectHabit(rawMigratedHabit.copy(id = newId)))
                                newId
                            } else {
                                db.habitDao().insert(rawMigratedHabit)
                            }
                        }
                        if (block.isCompleted) {
                            db.habitLogDao().upsert(
                                HabitLogEntity(habitId = targetId, dateIso = block.dateIso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
                            )
                        }
                    }
                    rawLogicalBody.tasks.forEach { task ->
                        val linked = task.linkedHabitId?.let { existingHabitsById[it] }
                        val targetId = if (linked != null) {
                            if (task.isTopThree && !linked.isTopThree) {
                                val updated = linked.copy(isTopThree = true)
                                db.habitDao().update(updated)
                                existingHabitsById[linked.id] = updated
                            }
                            linked.id
                        } else {
                            val rawMigratedHabit = HabitEntity(
                                name = task.title,
                                description = task.notes,
                                category = "Planning",
                                scheduleType = ScheduleType.ONCE,
                                startDateIso = task.dateIso,
                                isTopThree = task.isTopThree,
                                notes = task.notes,
                                linkedGoalId = task.linkedGoalId?.takeIf { it in validGoalIds },
                                sortOrder = nextOrder++
                            )
                            if (fieldProtector.isEncryptionEnabled) {
                                val newId = db.habitDao().insert(rawMigratedHabit.copy(notes = "", description = ""))
                                db.habitDao().update(fieldProtector.protectHabit(rawMigratedHabit.copy(id = newId)))
                                newId
                            } else {
                                db.habitDao().insert(rawMigratedHabit)
                            }
                        }
                        if (task.isCompleted) {
                            db.habitLogDao().upsert(
                                HabitLogEntity(habitId = targetId, dateIso = task.dateIso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
                            )
                        }
                    }
                } else {
                    // Preserve original TaskEntity & PlannerBlockEntity records, IDs, ordering, links, and Tomorrow's Top 3
                    val sanitizedTasks = body.tasks.map { t ->
                        t.copy(
                            linkedHabitId = t.linkedHabitId?.takeIf { it in validHabitIds },
                            linkedGoalId = t.linkedGoalId?.takeIf { it in validGoalIds }
                        )
                    }
                    if (sanitizedTasks.isNotEmpty()) db.taskDao().insertAll(sanitizedTasks)
                    val validTaskIds = db.taskDao().getAllTasks().map { it.id }.toSet()
                    val sanitizedBlocks = body.plannerBlocks.map { b ->
                        b.copy(
                            linkedHabitId = b.linkedHabitId?.takeIf { it in validHabitIds },
                            linkedTaskId = b.linkedTaskId?.takeIf { it in validTaskIds },
                            linkedGoalId = b.linkedGoalId?.takeIf { it in validGoalIds }
                        )
                    }
                    if (sanitizedBlocks.isNotEmpty()) db.plannerBlockDao().insertAll(sanitizedBlocks)
                }

                if (body.journalEntries.isNotEmpty()) db.journalDao().insertAll(body.journalEntries)
                val validTrackerLogs = body.trackerLogs.filter { it.trackerId in validTrackerIds }
                if (validTrackerLogs.isNotEmpty()) db.personalTrackerDao().insertLogs(validTrackerLogs)
                val finalHabitIds = db.habitDao().getAllHabits().map { it.id }.toSet()
                val finalTasks = db.taskDao().getAllTasks()
                restoredTaskMapForSkipKeys = finalTasks.associate { it.id to (it.dateIso to it.isCompleted) }
                val finalTaskIds = restoredTaskMapForSkipKeys.keys
                val finalBlockIds = db.plannerBlockDao().getAllBlocks().map { it.id }.toSet()
                val sanitizedFocusSessions = body.focusSessions.map { s ->
                    s.copy(
                        linkedHabitId = s.linkedHabitId?.takeIf { it in finalHabitIds },
                        linkedTaskId = s.linkedTaskId?.takeIf { it in finalTaskIds },
                        linkedGoalId = s.linkedGoalId?.takeIf { it in validGoalIds },
                        linkedBlockId = s.linkedBlockId?.takeIf { it in finalBlockIds }
                    )
                }
                if (sanitizedFocusSessions.isNotEmpty()) db.focusSessionDao().insertAll(sanitizedFocusSessions)
                if (body.customTemplates.isNotEmpty()) db.customTemplateDao().insertAll(body.customTemplates)
                if (body.reviewRecords.isNotEmpty()) db.reviewRecordDao().insertAll(body.reviewRecords)
                if (sanitizedRewards.isNotEmpty()) db.rewardDao().upsertAll(sanitizedRewards)
                if (body.inboxItems.isNotEmpty()) db.inboxDao().insertAll(body.inboxItems)
                body.timetableBatches.forEach { db.timetableDao().insertBatch(it) }
                val validBatchIds = db.timetableDao().getAllBatches().map { it.id }.toSet()
                val validTtEntries = body.timetableEntries.filter { it.batchId in validBatchIds }
                if (validTtEntries.isNotEmpty()) db.timetableDao().insertAllEntries(validTtEntries)
                val validEntryIds = db.timetableDao().getAllEntries().map { it.id }.toSet()
                val validTtOverrides = body.timetableOverrides.filter { it.entryId in validEntryIds }
                validTtOverrides.forEach { db.timetableDao().upsertOverride(it) }

                val validJournalIds = db.journalDao().getAllEntries().map { it.id }.toSet()
                val encryptRestoredVoice = sanitizedSettings.voiceJournalEncryptFiles || existingSettings.appLockEnabled
                val restoredVoiceAttachments = body.voiceJournalAttachments
                    .filter { it.journalEntryId in validJournalIds && VoiceJournalStorage.isSafeRelativePath(it.relativePath) }
                    .mapNotNull { att ->
                        val encodedAudio = body.voiceAudioAssets[att.relativePath]
                        if (encodedAudio != null && encodedAudio.length <= MAX_ENCODED_SINGLE_AUDIO_CHARS && context != null) {
                            val rawBytes = try {
                                Base64.decode(encodedAudio, Base64.DEFAULT)
                            } catch (err: IllegalArgumentException) {
                                // This is the user's own audio. It is about to disappear, so say so.
                                BackupDiagnostics.record(
                                    BackupDiagnostics.CODE_VOICE_ASSET_DROPPED,
                                    "voice clip ${att.relativePath} could not be decoded (${err.message ?: "bad base64"})"
                                )
                                null
                            }
                            if (rawBytes != null && rawBytes.size > MAX_VOICE_BACKUP_BYTES) {
                                BackupDiagnostics.record(
                                    BackupDiagnostics.CODE_VOICE_ASSET_TOO_LARGE,
                                    "voice clip ${att.relativePath} is ${rawBytes.size} bytes, over the $MAX_VOICE_BACKUP_BYTES limit"
                                )
                            }
                            val written = if (rawBytes != null && rawBytes.size <= MAX_VOICE_BACKUP_BYTES) {
                                VoiceJournalStorage.writeImportedAudioBytes(
                                    context = context,
                                    relativePath = att.relativePath,
                                    plaintextAudioBytes = rawBytes,
                                    encryptAtRest = encryptRestoredVoice,
                                    stagingDir = restoreStagingRoot?.let { File(it, "voice") }
                                )
                            } else null
                            written?.let { (safePath, isEnc) ->
                                att.copy(
                                    relativePath = safePath,
                                    sizeBytes = rawBytes?.size?.toLong() ?: att.sizeBytes,
                                    isEncryptedFile = isEnc
                                )
                            }
                        } else if (context == null || VoiceJournalStorage.resolveAudioFile(context, att.relativePath)?.exists() == true) {
                            att
                        } else {
                            // Metadata-only backup: preserve attachment metadata clearly with 0 bytes on disk
                            att.copy(sizeBytes = 0L, isEncryptedFile = false)
                        }
                    }
                restoredVoiceAttachments.forEach { db.voiceJournalDao().upsert(it) }
                referencedVoicePathsForCleanup = restoredVoiceAttachments.map { it.relativePath }.toSet()

                val validCommitments = body.commitmentChallenges.filter { it.habitId in finalHabitIds }
                validCommitments.forEach { db.commitmentChallengeDao().upsert(it) }
                body.guidedProgramEnrollments.forEach { db.guidedProgramDao().upsert(it) }
                body.rewardLedgerEntries.forEach { db.rewardLedgerDao().upsert(it) }
                if (body.bookReadingStates.isNotEmpty()) db.libraryDao().insertAllReadingStates(body.bookReadingStates)
                if (body.bookHighlights.isNotEmpty()) db.libraryDao().insertAllHighlights(body.bookHighlights)
                if (body.bookBookmarks.isNotEmpty()) db.libraryDao().insertAllBookmarks(body.bookBookmarks)
                if (body.bookReadingSessions.isNotEmpty()) db.libraryDao().insertAllReadingSessions(body.bookReadingSessions)
                if (body.bookAppliedActions.isNotEmpty()) db.libraryDao().insertAllAppliedActions(body.bookAppliedActions)

                // Digital Diary tables (with graceful legacy backup fallback & missing-media tolerance)
                val encryptRestoredMedia = sanitizedSettings.appLockEnabled
                val restoredNotebooks = if (body.diaryNotebooks.isNotEmpty()) {
                    body.diaryNotebooks.map { nb ->
                        val rel = nb.customCoverPath
                        val b64 = if (rel.isNotBlank()) body.diaryMediaAssets[rel] else null
                        if (rel.isNotBlank() && b64 != null && context != null) {
                            val ok = `in`.evorez.executing.platform.journal.DiaryMediaStorage.restoreMediaFromBackupBase64(
                                context = context,
                                relativePath = rel,
                                payloadBase64 = b64,
                                encryptAtRest = encryptRestoredMedia,
                                stagingDir = restoreStagingRoot?.let { File(it, "diary") }
                            )
                            if (ok) nb else nb.copy(customCoverPath = "")
                        } else if (rel.isNotBlank() && context != null && `in`.evorez.executing.platform.journal.DiaryMediaStorage.resolveMediaFile(context, rel)?.exists() != true) {
                            nb.copy(customCoverPath = "")
                        } else {
                            nb
                        }
                    }
                } else {
                    val now = System.currentTimeMillis()
                    listOf(
                        `in`.evorez.executing.data.db.DiaryNotebookEntity(
                            id = 1L,
                            slug = "my_diary",
                            title = "My Diary",
                            subtitle = "Personal daily reflections & memories",
                            createdAtMillis = now,
                            updatedAtMillis = now,
                            lastActivityAtMillis = now
                        )
                    )
                }
                db.diaryDao().insertAllNotebooks(restoredNotebooks)
                val validNotebookIds = db.diaryDao().getAllNotebooks().map { it.id }.toSet()
                val defaultNbId = validNotebookIds.firstOrNull() ?: 1L

                val metaMap = body.diaryEntryMeta.associateBy { it.journalEntryId }
                val synthesizedMeta = validJournalIds.map { entryId ->
                    val m = metaMap[entryId]
                    if (m != null) {
                        m.copy(notebookId = m.notebookId.takeIf { it in validNotebookIds } ?: defaultNbId)
                    } else {
                        `in`.evorez.executing.data.db.DiaryEntryMetaEntity(
                            journalEntryId = entryId,
                            notebookId = defaultNbId
                        )
                    }
                }
                if (synthesizedMeta.isNotEmpty()) db.diaryDao().insertAllEntryMeta(synthesizedMeta)

                val restoredDiaryAttachments = body.diaryAttachments
                    .filter { it.journalEntryId in validJournalIds && `in`.evorez.executing.platform.journal.DiaryMediaStorage.isSafeRelativePath(it.relativePath) }
                    .map { att ->
                        val b64 = body.diaryMediaAssets[att.relativePath]
                        if (b64 != null && context != null) {
                            val ok = `in`.evorez.executing.platform.journal.DiaryMediaStorage.restoreMediaFromBackupBase64(
                                context = context,
                                relativePath = att.relativePath,
                                payloadBase64 = b64,
                                encryptAtRest = encryptRestoredMedia
                            )
                            if (ok) att.copy(isEncryptedFile = encryptRestoredMedia) else att.copy(sizeBytes = 0L, isEncryptedFile = false)
                        } else if (context == null || `in`.evorez.executing.platform.journal.DiaryMediaStorage.resolveMediaFile(context, att.relativePath)?.exists() == true) {
                            att
                        } else {
                            // Missing media tolerance: retain caption/metadata gracefully without failing restore
                            att.copy(sizeBytes = 0L, isEncryptedFile = false)
                        }
                    }
                if (restoredDiaryAttachments.isNotEmpty()) db.diaryDao().insertAllAttachments(restoredDiaryAttachments)
                referencedDiaryMediaForCleanup = buildSet {
                    restoredNotebooks.forEach { if (it.customCoverPath.isNotBlank()) add(it.customCoverPath) }
                    restoredDiaryAttachments.forEach { add(it.relativePath) }
                }

                val validDecorations = body.diaryDecorations.filter { it.journalEntryId in validJournalIds }
                if (validDecorations.isNotEmpty()) db.diaryDao().insertAllDecorations(validDecorations)

                val validSketches = body.diarySketches.filter { it.journalEntryId in validJournalIds }
                if (validSketches.isNotEmpty()) db.diaryDao().insertAllSketches(validSketches)

                val validBookmarks = body.diaryBookmarks.filter { it.journalEntryId in validJournalIds && it.notebookId in validNotebookIds }
                if (validBookmarks.isNotEmpty()) db.diaryDao().insertAllBookmarks(validBookmarks)

                if (body.diaryTemplates.isNotEmpty()) db.diaryDao().insertAllTemplates(body.diaryTemplates)
                if (body.diaryDrafts.isNotEmpty()) db.diaryDao().insertAllDrafts(body.diaryDrafts)
            }
            // The database transaction has committed: media may now enter the workspace.
            if (restoreStagingRoot != null && context != null) commitStagedAttachments(context, restoreStagingRoot)
            val finalSanitizedSettings = sanitizedSettings.copy(
                skippedTaskKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.sanitize(
                    keys = sanitizedSettings.skippedTaskKeys,
                    validTasksById = restoredTaskMapForSkipKeys
                )
            )
            onAfterDbCommit()
            if (journalFile != null) {
                writeJournalAtomically(
                    journalFile,
                    PendingRestoreJournal(
                        phase = PendingRestoreJournal.PHASE_DB_COMMITTED_PREFS_PENDING,
                        preRestoreSnapshot = preRestoreSnapshot,
                        targetSettings = finalSanitizedSettings
                    ),
                    journalCryptoEngine = journalCryptoEngine
                )
            }
            onAfterJournalPhaseFlip()
            try {
                onReplaceSettings(finalSanitizedSettings)
                journalFile?.delete()
                if (context != null) {
                    runCatching {
                        VoiceJournalStorage.cleanupTempAndOrphans(
                            context = context,
                            referencedRelativePaths = referencedVoicePathsForCleanup
                        )
                    }
                    runCatching {
                        `in`.evorez.executing.platform.journal.DiaryMediaStorage.cleanupOrphans(
                            context = context,
                            referencedRelativePaths = referencedDiaryMediaForCleanup
                        )
                    }
                }
            } catch (prefsErr: Throwable) {
                runCatching { restoreSnapshotToDb(db, preRestoreSnapshot) }
                journalFile?.delete()
                throw prefsErr
            }
            valid.preview
        }
        }
    }

    /** Moves every staged attachment into the bound workspace and removes the staging area. */
    private fun commitStagedAttachments(context: Context, stagingRoot: File) {
        moveStagedFiles(
            from = File(stagingRoot, "voice"),
            to = `in`.evorez.executing.platform.journal.VoiceJournalStorage.rootDir(context)
        )
        moveStagedFiles(
            from = File(stagingRoot, "diary"),
            to = `in`.evorez.executing.platform.journal.DiaryMediaStorage.rootDir(context)
        )
        runCatching { stagingRoot.deleteRecursively() }
    }

    private fun moveStagedFiles(from: File, to: File?) {
        if (to == null || !from.isDirectory) return
        val children = from.listFiles() ?: return
        children.forEach { child ->
            if (child.isDirectory) return@forEach
            runCatching {
                if (!to.exists()) to.mkdirs()
                val target = File(to, child.name)
                if (target.exists()) target.delete()
                if (!child.renameTo(target)) child.copyTo(target, overwrite = true)
                child.delete()
            }
        }
    }

    private fun sanitizeRestoredRewards(
        bodyRewards: List<RewardRecordEntity>,
        existingRewards: List<RewardRecordEntity>,
        existingConsumedClaims: Set<String>
    ): List<RewardRecordEntity> = bodyRewards.map { record ->
        val isClaimablePass = record.rewardType == RewardType.TEMPORARY_PREMIUM ||
            record.rewardType == RewardType.TEMPORARY_EDITION
        when {
            isClaimablePass &&
                record.rewardId in existingConsumedClaims &&
                record.status in setOf(
                    RewardLifecycleStatus.LOCKED,
                    RewardLifecycleStatus.EARNED,
                    RewardLifecycleStatus.CLAIMABLE
                ) -> {
                val existingMatch = existingRewards.firstOrNull { it.rewardId == record.rewardId }
                record.copy(
                    status = existingMatch?.status?.takeIf {
                        it in setOf(
                            RewardLifecycleStatus.PENDING_VERIFICATION,
                            RewardLifecycleStatus.ACTIVE,
                            RewardLifecycleStatus.EXPIRED
                        )
                    } ?: RewardLifecycleStatus.EXPIRED,
                    claimedAtMillis = existingMatch?.claimedAtMillis ?: System.currentTimeMillis(),
                    verificationStatus = existingMatch?.verificationStatus ?: RewardVerificationStatus.PENDING_SERVER_VERIFICATION
                )
            }

            record.rewardType == RewardType.TEMPORARY_PREMIUM &&
                record.status == RewardLifecycleStatus.ACTIVE &&
                (record.verificationStatus != RewardVerificationStatus.TRUSTED_VERIFIED || record.verificationProofId.isNullOrBlank()) -> {
                record.copy(
                    status = RewardLifecycleStatus.PENDING_VERIFICATION,
                    activatedAtMillis = null,
                    expiresAtMillis = null,
                    verificationStatus = RewardVerificationStatus.UNVERIFIED,
                    verificationProofId = null
                )
            }

            record.rewardType == RewardType.TEMPORARY_EDITION &&
                record.status == RewardLifecycleStatus.ACTIVE &&
                record.verificationStatus != RewardVerificationStatus.TRUSTED_VERIFIED &&
                record.verificationStatus != RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED -> {
                record.copy(
                    status = RewardLifecycleStatus.EXPIRED,
                    activatedAtMillis = null,
                    expiresAtMillis = null,
                    verificationStatus = RewardVerificationStatus.UNVERIFIED,
                    verificationProofId = null
                )
            }

            else -> record
        }
    }

    private fun sanitizeRestoredSettings(
        body: BackupDataBody,
        existingSettings: AppSettings,
        sanitizedRewards: List<RewardRecordEntity>,
        mergedConsumedClaims: Set<String>
    ): AppSettings {
        val validRestoredFeaturedId = body.settings.featuredBadgeRankId.trim().takeIf { fid ->
            fid.isNotEmpty() && (
                fid in body.settings.rankUnlockRecords.keys ||
                    sanitizedRewards.any { r ->
                        r.milestoneId == fid &&
                            r.rewardType == RewardType.BADGE &&
                            r.status == RewardLifecycleStatus.COMPLETED
                    }
                )
        } ?: ""
        val hasRestoredMaxAura = sanitizedRewards.any { r ->
            r.rewardId == RewardRegistry.REWARD_365D_MAX_AURA_COSMETIC &&
                r.status == RewardLifecycleStatus.COMPLETED
        } || "rank_8_the_executor" in body.settings.rankUnlockRecords.keys
        // swallow-ok: a bad stored watermark is treated as absent; the imported one still wins via listOfNotNull/maxOrNull
        val existingHighestDate = existingSettings.streakHighestObservedDateIso.trim()
            .takeIf { it.isNotEmpty() }
            // swallow-ok: an unreadable stored watermark is simply treated as absent
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        // swallow-ok: a bad imported watermark is treated as absent and clamped by MIN_PLAUSIBLE_WATERMARK_DATE below
        val importedHighestDate = body.settings.streakHighestObservedDateIso.trim()
            .takeIf { it.isNotEmpty() }
            // swallow-ok: an unreadable imported watermark is dropped, then clamped below
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.takeIf { !it.isBefore(MIN_PLAUSIBLE_WATERMARK_DATE) }
        val safeHighestObservedDateIso = listOfNotNull(existingHighestDate, importedHighestDate)
            .maxOrNull()
            ?.toString()
            ?: ""
        val nowMs = System.currentTimeMillis()
        val decodedPass = `in`.evorez.executing.domain.engine.EntitlementResolver
            .decodeEditionPass(body.settings.localTemporaryEditionPassJson)
            ?.takeIf { it.isActive(nowMs) }
        val safeTempPassJson = `in`.evorez.executing.domain.engine.EntitlementResolver
            .encodeEditionPass(decodedPass)
        val safeTempVarCosmeticsJson = `in`.evorez.executing.domain.engine.VariableRewardEngine.encodeTemporaryCosmetics(
            `in`.evorez.executing.domain.engine.VariableRewardEngine.activeTemporaryCosmetics(
                body.settings.variableRewardTempCosmeticsJson,
                nowMs
            )
        )
        return body.settings.copy(
            appLockEnabled = existingSettings.appLockEnabled,
            profilePhotoPath = "",
            streakHighestObservedDateIso = safeHighestObservedDateIso,
            streakRescueEnabled = false,
            consumedRewardClaims = mergedConsumedClaims,
            celebratedRankIds = body.settings.celebratedRankIds + existingSettings.celebratedRankIds,
            featuredBadgeRankId = validRestoredFeaturedId,
            maxAuraEnabled = if (hasRestoredMaxAura) body.settings.maxAuraEnabled else true,
            gamificationV2 = body.settings.gamificationV2.copy(
                pendingInitiationCelebrationRankId = "",
                localTemporaryEditionPassJson = safeTempPassJson,
                variableRewardTempCosmeticsJson = safeTempVarCosmeticsJson,
                variableRewardDailyRollLimit = body.settings.variableRewardDailyRollLimit.coerceIn(1, 20)
            ),
            activeFocusRunning = false,
            activeFocusSessionId = "",
            activeFocusStartEpochMs = 0L,
            activeFocusElapsedRealtimeMs = 0L,
            activeFocusAccumulatedMs = 0L,
            activeFocusSessionAnchorMs = 0L,
            activeFocusLinkedBlockId = -1L,
            focusPendingSessionJson = "",
            focusLastPromptedScheduleKeys = emptySet(),
            focusUnverifiedShortFormPackages = emptySet(),
            dismissedRiskHabitKeys = emptySet(),
            lastForegroundVisitEpochMs = 0L,
            welcomeBackPromptedInactivityKey = "",
            guidedRoutineStateJson = "",
            missedQuietRemindersJson = "",
            dailyQuoteRefreshOffset = 0,
            dailyQuoteRefreshDateIso = "",
            favoriteQuoteIds = `in`.evorez.executing.domain.engine.DailyQuoteCatalog.normalizeFavoriteIds(body.settings.favoriteQuoteIds),
            cloudSyncEnabled = false,
            cloudSyncUri = "",
            markdownExportUri = "",
            markdownExportEnabled = false,
            markdownAutoExportEnabled = false,
            streakFreezeTokens = body.settings.streakFreezeTokens.coerceIn(0, body.settings.streakFreezeMaxTokens.coerceIn(1, 10)),
            lastCloudSyncAtMillis = 0L,
            lastLocalBackupAtMillis = existingSettings.lastLocalBackupAtMillis,
            cloudAccountV1 = existingSettings.cloudAccountV1
        ).withReaderPreferences(body.settings.toReaderPreferencesState()).let { s ->
            s.copy(readerV1 = s.readerV1.copy(readerBrightnessOverride = -1f))
        }
    }

    /**
     * Completes or rolls back an interrupted backup restore after unexpected process termination
     * between Room commit and DataStore replacement. Safe to run on startup; returns true when
     * an interrupted restore journal was found and reconciled.
     */
    suspend fun recoverPendingRestoreIfNeeded(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        journalFile: File,
        context: Context? = null,
        journalCryptoEngine: SelectiveCryptoEngine? = defaultJournalCryptoEngineOrNull()
    ): Boolean = backupLifecycleMutex.withLock {
        val deletionFile = pendingDeletionFileFor(journalFile)
        if (deletionFile.exists()) {
            clearAllUserDataInternal(db, prefs, context, journalFile)
            return@withLock true
        }
        if (!journalFile.exists()) return@withLock false
        val journal = runCatching {
            val raw = journalFile.readText()
            val payload = if (SelectiveCryptoEngine.isEncryptedPayload(raw)) {
                val engine = journalCryptoEngine ?: throw IllegalStateException("No journal crypto engine")
                when (val dec = engine.decrypt(raw, JOURNAL_CRYPTO_CONTEXT)) {
                    is DecryptResult.Plaintext -> dec.value
                    is DecryptResult.Failed -> throw IllegalStateException("Journal decrypt failed: ${dec.reason}")
                }
            } else {
                raw
            }
            json.decodeFromString<PendingRestoreJournal>(payload)
        }.getOrNull()
        if (journal == null) {
            journalFile.delete()
            return@withLock false
        }
        return@withLock when (journal.phase) {
            PendingRestoreJournal.PHASE_DB_COMMITTED_PREFS_PENDING -> {
                val applied = runCatching { prefs.replaceAll(journal.targetSettings) }.isSuccess
                if (!applied) {
                    runCatching { restoreSnapshotToDb(db, journal.preRestoreSnapshot) }
                    runCatching { prefs.replaceAll(journal.preRestoreSnapshot.settings) }
                }
                journalFile.delete()
                true
            }
            else -> {
                runCatching { restoreSnapshotToDb(db, journal.preRestoreSnapshot) }
                runCatching { prefs.replaceAll(journal.preRestoreSnapshot.settings) }
                journalFile.delete()
                true
            }
        }
    }

    private suspend fun restoreSnapshotToDb(db: ExecutingDatabase, snapshot: BackupDataBody) {
        db.withTransaction {
            db.clearAllTables()
            // Insert parent tables first to satisfy foreign keys on rollback
            snapshot.goals.forEach { db.goalDao().insertGoal(it) }
            if (snapshot.milestones.isNotEmpty()) db.goalDao().insertMilestones(snapshot.milestones)
            snapshot.personalTrackers.forEach { db.personalTrackerDao().upsertTracker(it) }
            ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
            if (snapshot.habits.isNotEmpty()) db.habitDao().insertAll(snapshot.habits)
            if (snapshot.habitLogs.isNotEmpty()) db.habitLogDao().insertAll(snapshot.habitLogs)
            snapshot.routines.forEach { db.routineDao().insertRoutine(it) }
            if (snapshot.routineCrossRefs.isNotEmpty()) db.routineDao().insertCrossRefs(snapshot.routineCrossRefs)
            if (snapshot.tasks.isNotEmpty()) db.taskDao().insertAll(snapshot.tasks)
            if (snapshot.plannerBlocks.isNotEmpty()) db.plannerBlockDao().insertAll(snapshot.plannerBlocks)
            if (snapshot.journalEntries.isNotEmpty()) db.journalDao().insertAll(snapshot.journalEntries)
            if (snapshot.trackerLogs.isNotEmpty()) db.personalTrackerDao().insertLogs(snapshot.trackerLogs)
            if (snapshot.focusSessions.isNotEmpty()) db.focusSessionDao().insertAll(snapshot.focusSessions)
            if (snapshot.customTemplates.isNotEmpty()) db.customTemplateDao().insertAll(snapshot.customTemplates)
            if (snapshot.reviewRecords.isNotEmpty()) db.reviewRecordDao().insertAll(snapshot.reviewRecords)
            if (snapshot.rewards.isNotEmpty()) db.rewardDao().upsertAll(snapshot.rewards)
            if (snapshot.inboxItems.isNotEmpty()) db.inboxDao().insertAll(snapshot.inboxItems)
            snapshot.timetableBatches.forEach { db.timetableDao().insertBatch(it) }
            if (snapshot.timetableEntries.isNotEmpty()) db.timetableDao().insertAllEntries(snapshot.timetableEntries)
            snapshot.timetableOverrides.forEach { db.timetableDao().upsertOverride(it) }
            snapshot.voiceJournalAttachments.forEach { db.voiceJournalDao().upsert(it) }
            snapshot.commitmentChallenges.forEach { db.commitmentChallengeDao().upsert(it) }
            snapshot.guidedProgramEnrollments.forEach { db.guidedProgramDao().upsert(it) }
            snapshot.rewardLedgerEntries.forEach { db.rewardLedgerDao().upsert(it) }
            if (snapshot.bookReadingStates.isNotEmpty()) db.libraryDao().insertAllReadingStates(snapshot.bookReadingStates)
            if (snapshot.bookHighlights.isNotEmpty()) db.libraryDao().insertAllHighlights(snapshot.bookHighlights)
            if (snapshot.bookBookmarks.isNotEmpty()) db.libraryDao().insertAllBookmarks(snapshot.bookBookmarks)
            if (snapshot.bookReadingSessions.isNotEmpty()) db.libraryDao().insertAllReadingSessions(snapshot.bookReadingSessions)
            if (snapshot.bookAppliedActions.isNotEmpty()) db.libraryDao().insertAllAppliedActions(snapshot.bookAppliedActions)
            if (snapshot.diaryNotebooks.isNotEmpty()) db.diaryDao().insertAllNotebooks(snapshot.diaryNotebooks)
            if (snapshot.diaryEntryMeta.isNotEmpty()) db.diaryDao().insertAllEntryMeta(snapshot.diaryEntryMeta)
            if (snapshot.diaryAttachments.isNotEmpty()) db.diaryDao().insertAllAttachments(snapshot.diaryAttachments)
            if (snapshot.diaryDecorations.isNotEmpty()) db.diaryDao().insertAllDecorations(snapshot.diaryDecorations)
            if (snapshot.diarySketches.isNotEmpty()) db.diaryDao().insertAllSketches(snapshot.diarySketches)
            if (snapshot.diaryBookmarks.isNotEmpty()) db.diaryDao().insertAllBookmarks(snapshot.diaryBookmarks)
            if (snapshot.diaryTemplates.isNotEmpty()) db.diaryDao().insertAllTemplates(snapshot.diaryTemplates)
            if (snapshot.diaryDrafts.isNotEmpty()) db.diaryDao().insertAllDrafts(snapshot.diaryDrafts)
        }
    }

    fun isRealAndroidRuntime(): Boolean {
        val fp = android.os.Build.FINGERPRINT
        return !fp.isNullOrBlank() && !fp.equals("robolectric", ignoreCase = true)
    }

    /**
     * Returns the Keystore crypto engine for protecting `PendingRestoreJournal` on disk.
     * On real Android runtimes, ALWAYS returns `SelectiveCryptoEngine()` so unavailable Keystore
     * fails closed instead of silently writing plaintext sensitive journals to disk.
     * Only permits `null` under Robolectric / pure JVM unit tests where AndroidKeyStore does not exist.
     */
    fun defaultJournalCryptoEngineOrNull(): SelectiveCryptoEngine? {
        if (isRealAndroidRuntime()) {
            return SelectiveCryptoEngine()
        }
        return runCatching {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            javax.crypto.KeyGenerator.getInstance(
                android.security.keystore.KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
            )
            SelectiveCryptoEngine()
        }.getOrNull()
    }

    private fun normalizeZeroIdsForLocalRestore(body: BackupDataBody): BackupDataBody {
        var nextGoalId = (body.goals.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextHabitId = (body.habits.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextTaskId = (body.tasks.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextBlockId = (body.plannerBlocks.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextJournalId = (body.journalEntries.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextInboxId = (body.inboxItems.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextVoiceId = (body.voiceJournalAttachments.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextCommitmentId = (body.commitmentChallenges.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextProgramId = (body.guidedProgramEnrollments.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextHighlightId = (body.bookHighlights.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextBookmarkId = (body.bookBookmarks.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextSessionId = (body.bookReadingSessions.maxOfOrNull { it.id } ?: 0L) + 1L
        var nextAppliedId = (body.bookAppliedActions.maxOfOrNull { it.id } ?: 0L) + 1L

        val goals = if (body.goals.any { it.id == 0L }) {
            body.goals.map { if (it.id == 0L) it.copy(id = nextGoalId++) else it }
        } else body.goals
        val habits = if (body.habits.any { it.id == 0L }) {
            body.habits.map { if (it.id == 0L) it.copy(id = nextHabitId++) else it }
        } else body.habits
        val tasks = if (body.tasks.any { it.id == 0L }) {
            body.tasks.map { if (it.id == 0L) it.copy(id = nextTaskId++) else it }
        } else body.tasks
        val blocks = if (body.plannerBlocks.any { it.id == 0L }) {
            body.plannerBlocks.map { if (it.id == 0L) it.copy(id = nextBlockId++) else it }
        } else body.plannerBlocks
        val journals = if (body.journalEntries.any { it.id == 0L }) {
            body.journalEntries.map { if (it.id == 0L) it.copy(id = nextJournalId++) else it }
        } else body.journalEntries
        val inboxItems = if (body.inboxItems.any { it.id == 0L }) {
            body.inboxItems.map { if (it.id == 0L) it.copy(id = nextInboxId++) else it }
        } else body.inboxItems
        val voiceAttachments = if (body.voiceJournalAttachments.any { it.id == 0L }) {
            body.voiceJournalAttachments.map { if (it.id == 0L) it.copy(id = nextVoiceId++) else it }
        } else body.voiceJournalAttachments
        val commitments = if (body.commitmentChallenges.any { it.id == 0L }) {
            body.commitmentChallenges.map { if (it.id == 0L) it.copy(id = nextCommitmentId++) else it }
        } else body.commitmentChallenges
        val programs = if (body.guidedProgramEnrollments.any { it.id == 0L }) {
            body.guidedProgramEnrollments.map { if (it.id == 0L) it.copy(id = nextProgramId++) else it }
        } else body.guidedProgramEnrollments
        val bookHighlights = if (body.bookHighlights.any { it.id == 0L }) {
            body.bookHighlights.map { if (it.id == 0L) it.copy(id = nextHighlightId++) else it }
        } else body.bookHighlights
        val bookBookmarks = if (body.bookBookmarks.any { it.id == 0L }) {
            body.bookBookmarks.map { if (it.id == 0L) it.copy(id = nextBookmarkId++) else it }
        } else body.bookBookmarks
        val bookReadingSessions = if (body.bookReadingSessions.any { it.id == 0L }) {
            body.bookReadingSessions.map { if (it.id == 0L) it.copy(id = nextSessionId++) else it }
        } else body.bookReadingSessions
        val bookAppliedActions = if (body.bookAppliedActions.any { it.id == 0L }) {
            body.bookAppliedActions.map { if (it.id == 0L) it.copy(id = nextAppliedId++) else it }
        } else body.bookAppliedActions

        return body.copy(
            goals = goals,
            habits = habits,
            tasks = tasks,
            plannerBlocks = blocks,
            journalEntries = journals,
            inboxItems = inboxItems,
            voiceJournalAttachments = voiceAttachments,
            commitmentChallenges = commitments,
            guidedProgramEnrollments = programs,
            bookHighlights = bookHighlights,
            bookBookmarks = bookBookmarks,
            bookReadingSessions = bookReadingSessions,
            bookAppliedActions = bookAppliedActions
        )
    }

    private fun writeJournalAtomically(
        file: File,
        journal: PendingRestoreJournal,
        journalCryptoEngine: SelectiveCryptoEngine? = defaultJournalCryptoEngineOrNull()
    ) {
        val serialized = canonicalJson.encodeToString(journal)
        val persistedText = if (journalCryptoEngine != null) {
            journalCryptoEngine.encrypt(serialized, JOURNAL_CRYPTO_CONTEXT)
        } else {
            serialized
        }
        writeBytesAtomically(file, persistedText.toByteArray(Charsets.UTF_8))
    }

    private fun writeBytesAtomically(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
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

    suspend fun hasPopulatedDatabase(db: ExecutingDatabase): Boolean {
        if (db.habitDao().getAllHabits().isNotEmpty()) return true
        if (db.habitLogDao().getAllLogs().isNotEmpty()) return true
        if (db.taskDao().getAllTasks().isNotEmpty()) return true
        if (db.goalDao().getAllGoals().isNotEmpty()) return true
        if (db.plannerBlockDao().getAllBlocks().isNotEmpty()) return true
        if (db.journalDao().getAllEntries().isNotEmpty()) return true
        if (db.personalTrackerDao().getAllTrackerLogs().isNotEmpty()) return true
        if (db.personalTrackerDao().getAllTrackers().any { !it.isBuiltIn }) return true
        if (db.focusSessionDao().getAllSessions().isNotEmpty()) return true
        if (db.routineDao().getAllRoutines().isNotEmpty()) return true
        if (db.inboxDao().getAllItems().isNotEmpty()) return true
        if (db.timetableDao().getAllBatches().isNotEmpty()) return true
        if (db.reviewRecordDao().getAllReviews().isNotEmpty()) return true
        if (db.voiceJournalDao().getAllAttachments().isNotEmpty()) return true
        if (db.libraryDao().getAllReadingStates().isNotEmpty()) return true
        if (db.libraryDao().getAllHighlights().isNotEmpty()) return true
        if (db.libraryDao().getAllBookmarks().isNotEmpty()) return true
        if (db.diaryDao().getAllEntryMeta().isNotEmpty()) return true
        if (db.diaryDao().getAllAttachments().isNotEmpty()) return true
        if (db.diaryDao().getAllSketches().isNotEmpty()) return true
        if (db.diaryDao().getAllDrafts().isNotEmpty()) return true
        return false
    }

    /**
     * Computes a deterministic SHA-256 fingerprint of logical user content + durable settings so
     * automatic cloud backups skip redundant uploads when nothing meaningful changed.
     */
    suspend fun computeCanonicalContentFingerprint(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector(),
        includeVoiceAudio: Boolean = false,
        context: Context? = null
    ): String {
        val rawJson = createBackupJson(
            db = db,
            prefs = prefs,
            fieldProtector = fieldProtector,
            includeVoiceAudio = includeVoiceAudio,
            context = context
        )
        val parsed = json.decodeFromString(BackupEnvelope.serializer(), rawJson)
        val stableSettings = parsed.data.settings.copy(
            lastCloudSyncAtMillis = 0L,
            lastLocalBackupAtMillis = 0L,
            cloudSyncEnabled = false,
            cloudSyncUri = "",
            cloudAccountV1 = `in`.evorez.executing.domain.model.CloudAccountExtensionSettings()
        )
        return sha256(canonicalJson.encodeToString(parsed.data.copy(settings = stableSettings)))
    }

    suspend fun clearAllUserData(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        context: Context? = null,
        journalFile: File? = context?.let { defaultRestoreJournalFile(it) },
        preserveCloudAccount: Boolean = false
    ) {
        backupLifecycleMutex.withLock {
            clearAllUserDataInternal(db, prefs, context, journalFile, preserveCloudAccount)
        }
    }

    private suspend fun clearAllUserDataInternal(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        context: Context?,
        journalFile: File?,
        preserveCloudAccount: Boolean = false
    ) {
        val currentSettings = try {
            prefs.getSnapshot()
        } catch (err: Exception) {
            BackupDiagnostics.record(
                BackupDiagnostics.CODE_SETTINGS_SNAPSHOT_UNAVAILABLE,
                "clearAllUserData could not read settings (${err.message ?: err::class.java.simpleName}); " +
                    "falling back to a fresh AppSettings, so the cloud account block is NOT preserved"
            )
            null
        }
        if (currentSettings == null) {
            // Without the snapshot the cloud account block cannot be preserved below, so the
            // settings fall back to a fresh AppSettings. Say so instead of silently downgrading.
            android.util.Log.w(
                "BackupManager",
                "clearAllUserData: settings snapshot unreadable - cloud account block not preserved"
            )
        }
        val deletionFile = journalFile?.let { pendingDeletionFileFor(it) }
        if (deletionFile != null) {
            writeBytesAtomically(deletionFile, """{"status":"pending"}""".toByteArray(Charsets.UTF_8))
        }

        // Remove any interrupted-restore journal first so a crash or restart cannot resurrect wiped data.
        deleteRestoreJournalFiles(journalFile)

        if (context != null) {
            runCatching { FocusForegroundService.stop(context) }
            runCatching { context.stopService(Intent(context, AlarmRingingService::class.java)) }
            runCatching { ReminderScheduler.cancelAll(context) }
        }

        db.withTransaction {
            db.clearAllTables()
            ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
        }
        val nextSettings = if (preserveCloudAccount && currentSettings != null) {
            AppSettings(
                onboardingCompleted = true,
                cloudAccountV1 = currentSettings.cloudAccountV1.copy(
                    lastCloudBackupPayloadDigest = "",
                    lastCloudStatus = `in`.evorez.executing.domain.model.CloudBackupSyncStatus.IDLE.name,
                    lastCloudStatusMessage = context?.getString(R.string.backup_local_data_cleared)
                        .orEmpty()
                )
            )
        } else {
            AppSettings(onboardingCompleted = true)
        }
        prefs.replaceAll(nextSettings)
        AppLockManager.clearSuppressRelock()
        AppLockManager.clearOneTimeAlarmGrants()
        AppLockManager.unlock()

        // Ensure no restore journal or encryption migration journal remains after DB + DataStore wipe.
        deleteRestoreJournalFiles(journalFile)
        if (context != null) {
            runCatching {
                val migFile = `in`.evorez.executing.data.security.SelectiveEncryptionMigrationCoordinator.defaultJournalFile(context)
                if (migFile.exists()) migFile.delete()
                val migTmp = File(migFile.parentFile, "${migFile.name}.tmp")
                if (migTmp.exists()) migTmp.delete()
            }
        }

        if (context != null) {
            AvatarImageHelper.deleteStoredAvatars(context, currentSettings?.profilePhotoPath.orEmpty())
            if (!preserveCloudAccount) {
                `in`.evorez.executing.data.cloud.ProfileAvatarDownloader.deleteAll(context)
                `in`.evorez.executing.data.cloud.CloudBackupCredentialStore.clearAll(context)
            }
            VoiceJournalStorage.deleteAllAudioFiles(context)
            `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteAllDiaryMedia(context)
            runCatching { File(context.cacheDir, "diary_exports").takeIf { it.exists() }?.deleteRecursively() }
            clearAppOwnedTempAndCacheFiles(context)
            runCatching { LauncherWidgetBindingStore.clearSensitiveSelections(context) }
            runCatching { LauncherWidgetVisualRenderer.clearBitmapCache() }
            runCatching { WidgetRefresher.refreshAll(context) }
        }

        // Delete pending-deletion marker only after every cleanup phase completes.
        if (deletionFile != null) {
            runCatching { deletionFile.delete() }
            runCatching { File(deletionFile.parentFile, "${deletionFile.name}.tmp").delete() }
        }
    }

    private fun deleteRestoreJournalFiles(journalFile: File?) {
        journalFile ?: return
        runCatching {
            if (journalFile.exists()) journalFile.delete()
            val tmp = File(journalFile.parentFile, "${journalFile.name}.tmp")
            if (tmp.exists()) tmp.delete()
        }
    }

    /**
     * Deletes only app-owned cached reports, share cards, export staging files, and temp files
     * inside app-private directories. Never touches independently exported user backups or external URIs.
     */
    private fun clearAppOwnedTempAndCacheFiles(context: Context) {
        runCatching {
            File(context.cacheDir, "reports").takeIf { it.exists() }?.deleteRecursively()
        }
        runCatching {
            File(context.cacheDir, "exports").takeIf { it.exists() }?.deleteRecursively()
        }
        runCatching {
            File(context.cacheDir, "backups").takeIf { it.exists() }?.deleteRecursively()
        }
        runCatching {
            context.cacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".tmp") }
                ?.forEach { it.delete() }
        }
        runCatching {
            context.filesDir.listFiles()?.filter { it.isFile && it.name.endsWith(".tmp") }
                ?.forEach { it.delete() }
        }
    }

    private fun hasDuplicateNonZeroIds(ids: List<Long>): Boolean {
        val nonZero = ids.filter { it > 0L }
        return nonZero.size != nonZero.distinct().size
    }

    private fun detectLegacyRoomV1Backup(
        schemaVersion: Int,
        data: BackupDataBody,
        rootDataObj: JsonObject?
    ): Boolean {
        if (schemaVersion != 1) return false
        if (data.tasks.isEmpty() && data.plannerBlocks.isEmpty()) return false
        if (data.rewards.isNotEmpty()) return false

        val habitsJson = (rootDataObj?.get("habits") as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        val unifiedHabitKeys = setOf("startTimeMinutes", "durationMinutes", "reminderMode", "isTopThree", "linkedTrackerId")
        if (habitsJson.any { obj -> unifiedHabitKeys.any { it in obj } }) {
            return false
        }

        val focusJson = (rootDataObj?.get("focusSessions") as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        if (focusJson.any { obj -> "linkedTaskId" in obj || "linkedBlockId" in obj }) {
            return false
        }

        val settingsObj = rootDataObj?.get("settings") as? JsonObject
        val postV1SettingKeys = setOf(
            "appEdition",
            "vertexDarkMode",
            "neonDarkMode",
            "luminaDarkMode",
            "mochiDarkMode",
            "streakHighestObservedDateIso",
            "rankUnlockRecords",
            "waterCupSizeMl",
            "dayClosingCompletedDateIso",
            "activeFocusMode",
            "showSmartNextAction",
            "consumedRewardClaims",
            "celebratedRankIds",
            "featuredBadgeRankId"
        )
        if (settingsObj != null && postV1SettingKeys.any { it in settingsObj }) {
            return false
        }

        // Only convert when habits are present and demonstrably lack unified v2+ fields;
        // ambiguous 0-habit schemaVersion=1 payloads preserve tasks/plannerBlocks losslessly.
        return habitsJson.isNotEmpty()
    }

    private fun collectPreviewWarnings(
        d: BackupDataBody,
        isLegacyV1: Boolean
    ): List<String> {
        val warnings = mutableListOf<String>()
        if (isLegacyV1) {
            warnings += "Legacy v1 backup: pre-v2 tasks and planner blocks will be converted into unified habits."
        }
        val goalIds = d.goals.map { it.id }.filter { it > 0L }.toSet()
        val habitIds = d.habits.map { it.id }.filter { it > 0L }.toSet()
        val routineIds = d.routines.map { it.id }.filter { it > 0L }.toSet()
        val taskIds = d.tasks.map { it.id }.filter { it > 0L }.toSet()
        val blockIds = d.plannerBlocks.map { it.id }.filter { it > 0L }.toSet()
        val trackerIds = d.personalTrackers.map { it.id }.filter { it > 0L }.toSet()
        val batchIds = d.timetableBatches.map { it.id }.filter { it > 0L }.toSet()
        val ttEntryIds = d.timetableEntries.map { it.id }.filter { it > 0L }.toSet()

        val orphanMilestones = d.milestones.count { it.goalId !in goalIds }
        val orphanHabitLogs = d.habitLogs.count { it.habitId !in habitIds }
        val orphanCrossRefs = d.routineCrossRefs.count { it.routineId !in routineIds || it.habitId !in habitIds }
        val orphanTrackerLogs = if (trackerIds.isNotEmpty()) d.trackerLogs.count { it.trackerId !in trackerIds } else 0
        val orphanTimetableEntries = d.timetableEntries.count { it.batchId !in batchIds }
        val orphanTimetableOverrides = d.timetableOverrides.count { it.entryId !in ttEntryIds }
        val orphanTrackerLinks = if (trackerIds.isNotEmpty()) {
            d.habits.count { it.linkedTrackerId != null && it.linkedTrackerId !in trackerIds }
        } else {
            d.habits.count { it.linkedTrackerId != null && it.linkedTrackerId > 5L }
        }
        val orphanGoalLinks = d.habits.count { it.linkedGoalId != null && it.linkedGoalId !in goalIds } +
            d.tasks.count { it.linkedGoalId != null && it.linkedGoalId !in goalIds } +
            d.plannerBlocks.count { it.linkedGoalId != null && it.linkedGoalId !in goalIds } +
            d.focusSessions.count { it.linkedGoalId != null && it.linkedGoalId !in goalIds }
        val orphanHabitRefs = d.tasks.count { it.linkedHabitId != null && it.linkedHabitId !in habitIds } +
            d.plannerBlocks.count { it.linkedHabitId != null && it.linkedHabitId !in habitIds } +
            d.focusSessions.count { it.linkedHabitId != null && it.linkedHabitId !in habitIds }
        val orphanTaskBlockRefs = d.plannerBlocks.count { it.linkedTaskId != null && it.linkedTaskId !in taskIds } +
            d.focusSessions.count { it.linkedTaskId != null && it.linkedTaskId !in taskIds } +
            d.focusSessions.count { it.linkedBlockId != null && it.linkedBlockId !in blockIds }

        val droppedChildRecords = orphanMilestones + orphanHabitLogs + orphanCrossRefs + orphanTrackerLogs +
            orphanTimetableEntries + orphanTimetableOverrides
        if (droppedChildRecords > 0) {
            warnings += "$droppedChildRecords orphan record(s) (missing parent habit, goal, routine, tracker, or timetable) will be skipped."
        }
        val clearedLinks = orphanTrackerLinks + orphanGoalLinks + orphanHabitRefs + orphanTaskBlockRefs
        if (clearedLinks > 0) {
            warnings += "$clearedLinks missing relationship link(s) (goal, tracker, habit, or task reference) will be cleared safely."
        }
        if (d.voiceJournalAttachments.isNotEmpty() && d.voiceAudioAssets.isEmpty()) {
            warnings += "Voice note metadata (${d.voiceJournalAttachments.size}) is included without bundled audio files (metadata-only)."
        } else if (d.voiceAudioAssets.size < d.voiceJournalAttachments.size) {
            val omitted = d.voiceJournalAttachments.size - d.voiceAudioAssets.size
            warnings += "$omitted voice audio clip(s) were omitted due to the 10 MB backup audio cap; metadata will still restore."
        }
        return warnings
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

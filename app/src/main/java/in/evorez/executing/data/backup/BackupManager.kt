package `in`.evorez.executing.data.backup

import androidx.room.withTransaction
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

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
    val settings: AppSettings = AppSettings()
)

@Serializable
data class BackupEnvelope(
    val app: String = "EXECUTING",
    val vendor: String = "EVOREZ LABS",
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val checksumSha256: String,
    val data: BackupDataBody
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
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
    val routineCount: Int
)

sealed class BackupValidationResult {
    data class Valid(val envelope: BackupEnvelope, val preview: BackupPreview) : BackupValidationResult()
    data class Invalid(val reason: String) : BackupValidationResult()
}

object BackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val canonicalJson = Json {
        prettyPrint = false
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    suspend fun createBackupJson(db: ExecutingDatabase, prefs: PreferencesRepository): String {
        val body = BackupDataBody(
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
            settings = prefs.getSnapshot()
        )
        val digest = sha256(canonicalJson.encodeToString(body))
        val envelope = BackupEnvelope(
            checksumSha256 = digest,
            data = body
        )
        return json.encodeToString(envelope)
    }

    fun validateAndPreview(rawJson: String): BackupValidationResult {
        if (rawJson.isBlank()) {
            return BackupValidationResult.Invalid("The selected file is empty.")
        }
        val envelope = runCatching { json.decodeFromString<BackupEnvelope>(rawJson) }
            .getOrElse { err ->
                return BackupValidationResult.Invalid("Invalid backup format: ${err.message ?: "malformed JSON"}")
            }

        if (envelope.app != "EXECUTING") {
            return BackupValidationResult.Invalid("This file is not an EXECUTING backup.")
        }
        if (envelope.schemaVersion < 1 || envelope.schemaVersion > BackupEnvelope.CURRENT_SCHEMA_VERSION) {
            return BackupValidationResult.Invalid("Unsupported backup schema version: ${envelope.schemaVersion}.")
        }
        val computedHash = sha256(canonicalJson.encodeToString(envelope.data))
        if (!computedHash.equals(envelope.checksumSha256, ignoreCase = true)) {
            return BackupValidationResult.Invalid("Backup integrity check failed (checksum mismatch). Existing data was left untouched.")
        }

        val d = envelope.data
        return BackupValidationResult.Valid(
            envelope = envelope,
            preview = BackupPreview(
                schemaVersion = envelope.schemaVersion,
                exportedAtMillis = envelope.exportedAtMillis,
                habitCount = d.habits.size,
                habitLogCount = d.habitLogs.size,
                goalCount = d.goals.size,
                taskCount = d.tasks.size,
                blockCount = d.plannerBlocks.size,
                journalCount = d.journalEntries.size,
                focusSessionCount = d.focusSessions.size,
                routineCount = d.routines.size
            )
        )
    }

    suspend fun restoreFromJson(
        rawJson: String,
        db: ExecutingDatabase,
        prefs: PreferencesRepository
    ): Result<BackupPreview> {
        val validation = validateAndPreview(rawJson)
        if (validation is BackupValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.reason))
        }
        val valid = validation as BackupValidationResult.Valid
        val body = valid.envelope.data

        return runCatching {
            db.withTransaction {
                db.clearAllTables()

                // Insert parent tables first to satisfy foreign key constraints
                body.goals.forEach { db.goalDao().insertGoal(it) }
                if (body.milestones.isNotEmpty()) db.goalDao().insertMilestones(body.milestones)
                if (body.habits.isNotEmpty()) db.habitDao().insertAll(body.habits)
                if (body.habitLogs.isNotEmpty()) db.habitLogDao().insertAll(body.habitLogs)
                body.routines.forEach { db.routineDao().insertRoutine(it) }
                if (body.routineCrossRefs.isNotEmpty()) db.routineDao().insertCrossRefs(body.routineCrossRefs)
                if (body.tasks.isNotEmpty()) db.taskDao().insertAll(body.tasks)
                if (body.plannerBlocks.isNotEmpty()) db.plannerBlockDao().insertAll(body.plannerBlocks)
                if (body.journalEntries.isNotEmpty()) db.journalDao().insertAll(body.journalEntries)
                body.personalTrackers.forEach { db.personalTrackerDao().upsertTracker(it) }
                if (body.trackerLogs.isNotEmpty()) db.personalTrackerDao().insertLogs(body.trackerLogs)
                if (body.focusSessions.isNotEmpty()) db.focusSessionDao().insertAll(body.focusSessions)
                if (body.customTemplates.isNotEmpty()) db.customTemplateDao().insertAll(body.customTemplates)
                if (body.reviewRecords.isNotEmpty()) db.reviewRecordDao().insertAll(body.reviewRecords)

                ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
            }
            prefs.replaceAll(body.settings)
            valid.preview
        }
    }

    suspend fun clearAllUserData(db: ExecutingDatabase, prefs: PreferencesRepository) {
        db.withTransaction {
            db.clearAllTables()
            ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
        }
        prefs.replaceAll(AppSettings(onboardingCompleted = true))
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

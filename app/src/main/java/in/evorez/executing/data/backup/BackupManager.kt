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
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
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
    val rewards: List<RewardRecordEntity> = emptyList(),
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
            rewards = db.rewardDao().getAllRewards(),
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
        if (envelope.checksumSha256.isBlank()) {
            return BackupValidationResult.Invalid("Backup integrity check failed (missing checksum). Existing data was left untouched.")
        }
        val computedHash = sha256(canonicalJson.encodeToString(envelope.data))
        if (!computedHash.equals(envelope.checksumSha256, ignoreCase = true)) {
            return BackupValidationResult.Invalid("Backup integrity check failed (checksum mismatch). Existing data was left untouched.")
        }

        val d = envelope.data
        val habitIds = d.habits.map { it.id }
        if (habitIds.size != habitIds.distinct().size) {
            return BackupValidationResult.Invalid("Backup data is corrupted (duplicate habit IDs). Existing data was left untouched.")
        }
        if (d.habitLogs.any { it.dateIso.isBlank() }) {
            return BackupValidationResult.Invalid("Backup data is corrupted (missing log date). Existing data was left untouched.")
        }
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

            val sanitizedRewards = body.rewards.map { record ->
                when {
                    record.rewardType == RewardType.TEMPORARY_PREMIUM &&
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

                    else -> record
                }
            }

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
                settings = existingSettings
            )

            db.withTransaction {
                db.clearAllTables()

                // Insert parent tables first to satisfy foreign key constraints
                body.goals.forEach { db.goalDao().insertGoal(it) }
                if (body.milestones.isNotEmpty()) db.goalDao().insertMilestones(body.milestones)
                if (body.habits.isNotEmpty()) db.habitDao().insertAll(body.habits)
                if (body.habitLogs.isNotEmpty()) db.habitLogDao().insertAll(body.habitLogs)
                body.routines.forEach { db.routineDao().insertRoutine(it) }
                if (body.routineCrossRefs.isNotEmpty()) db.routineDao().insertCrossRefs(body.routineCrossRefs)
                // Migrate legacy v1 blocks/tasks into unified habits if present in older backups
                val existingHabitsById = db.habitDao().getAllHabits().associateBy { it.id }.toMutableMap()
                var nextOrder = (existingHabitsById.values.maxOfOrNull { it.sortOrder } ?: -1) + 1
                body.plannerBlocks.forEach { block ->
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
                        db.habitDao().insert(
                            HabitEntity(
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
                                linkedGoalId = block.linkedGoalId,
                                sortOrder = nextOrder++
                            )
                        )
                    }
                    if (block.isCompleted) {
                        db.habitLogDao().upsert(
                            HabitLogEntity(habitId = targetId, dateIso = block.dateIso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
                        )
                    }
                }
                body.tasks.forEach { task ->
                    val linked = task.linkedHabitId?.let { existingHabitsById[it] }
                    val targetId = if (linked != null) {
                        if (task.isTopThree && !linked.isTopThree) {
                            val updated = linked.copy(isTopThree = true)
                            db.habitDao().update(updated)
                            existingHabitsById[linked.id] = updated
                        }
                        linked.id
                    } else {
                        db.habitDao().insert(
                            HabitEntity(
                                name = task.title,
                                description = task.notes,
                                category = "Planning",
                                scheduleType = ScheduleType.ONCE,
                                startDateIso = task.dateIso,
                                isTopThree = task.isTopThree,
                                notes = task.notes,
                                linkedGoalId = task.linkedGoalId,
                                sortOrder = nextOrder++
                            )
                        )
                    }
                    if (task.isCompleted) {
                        db.habitLogDao().upsert(
                            HabitLogEntity(habitId = targetId, dateIso = task.dateIso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
                        )
                    }
                }
                if (body.journalEntries.isNotEmpty()) db.journalDao().insertAll(body.journalEntries)
                body.personalTrackers.forEach { db.personalTrackerDao().upsertTracker(it) }
                if (body.trackerLogs.isNotEmpty()) db.personalTrackerDao().insertLogs(body.trackerLogs)
                if (body.focusSessions.isNotEmpty()) db.focusSessionDao().insertAll(body.focusSessions)
                if (body.customTemplates.isNotEmpty()) db.customTemplateDao().insertAll(body.customTemplates)
                if (body.reviewRecords.isNotEmpty()) db.reviewRecordDao().insertAll(body.reviewRecords)
                if (sanitizedRewards.isNotEmpty()) db.rewardDao().upsertAll(sanitizedRewards)

                ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
            }
            val restoredHasSyncUri = body.settings.cloudSyncUri.isNotBlank()
            val sanitizedSettings = body.settings.copy(
                consumedRewardClaims = mergedConsumedClaims,
                celebratedRankIds = body.settings.celebratedRankIds + existingSettings.celebratedRankIds,
                cloudSyncEnabled = body.settings.cloudSyncEnabled && restoredHasSyncUri,
                lastCloudSyncAtMillis = if (restoredHasSyncUri) body.settings.lastCloudSyncAtMillis else 0L
            )
            try {
                prefs.replaceAll(sanitizedSettings)
            } catch (prefsErr: Throwable) {
                runCatching {
                    db.withTransaction {
                        db.clearAllTables()
                        preRestoreSnapshot.goals.forEach { db.goalDao().insertGoal(it) }
                        if (preRestoreSnapshot.milestones.isNotEmpty()) db.goalDao().insertMilestones(preRestoreSnapshot.milestones)
                        if (preRestoreSnapshot.habits.isNotEmpty()) db.habitDao().insertAll(preRestoreSnapshot.habits)
                        if (preRestoreSnapshot.habitLogs.isNotEmpty()) db.habitLogDao().insertAll(preRestoreSnapshot.habitLogs)
                        preRestoreSnapshot.routines.forEach { db.routineDao().insertRoutine(it) }
                        if (preRestoreSnapshot.routineCrossRefs.isNotEmpty()) db.routineDao().insertCrossRefs(preRestoreSnapshot.routineCrossRefs)
                        if (preRestoreSnapshot.tasks.isNotEmpty()) db.taskDao().insertAll(preRestoreSnapshot.tasks)
                        if (preRestoreSnapshot.plannerBlocks.isNotEmpty()) db.plannerBlockDao().insertAll(preRestoreSnapshot.plannerBlocks)
                        if (preRestoreSnapshot.journalEntries.isNotEmpty()) db.journalDao().insertAll(preRestoreSnapshot.journalEntries)
                        preRestoreSnapshot.personalTrackers.forEach { db.personalTrackerDao().upsertTracker(it) }
                        if (preRestoreSnapshot.trackerLogs.isNotEmpty()) db.personalTrackerDao().insertLogs(preRestoreSnapshot.trackerLogs)
                        if (preRestoreSnapshot.focusSessions.isNotEmpty()) db.focusSessionDao().insertAll(preRestoreSnapshot.focusSessions)
                        if (preRestoreSnapshot.customTemplates.isNotEmpty()) db.customTemplateDao().insertAll(preRestoreSnapshot.customTemplates)
                        if (preRestoreSnapshot.reviewRecords.isNotEmpty()) db.reviewRecordDao().insertAll(preRestoreSnapshot.reviewRecords)
                        if (preRestoreSnapshot.rewards.isNotEmpty()) db.rewardDao().upsertAll(preRestoreSnapshot.rewards)
                        ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
                    }
                }
                throw prefsErr
            }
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

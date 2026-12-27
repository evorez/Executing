package `in`.evorez.executing.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import `in`.evorez.executing.data.workspace.AccountScope
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.GoalHorizon
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.domain.model.TimetableInputSource
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * Sprint 1 — row-level account isolation (schema groundwork).
 *
 * Every row carries the stable account key of the Google account that owns it. Rows that predate
 * account scoping (or that were created before a user claimed the device) keep [UNCLAIMED_LOCAL]
 * until the owner explicitly imports them on first login.
 */
const val UNCLAIMED_ACCOUNT_ID = "UNCLAIMED_LOCAL"

/*
 * Sprint 1 (Option B) - accountId is a local column, never a portable one:
 *  - exports never contain it (@Transient on every entity), so the backup format stays
 *    account-agnostic;
 *  - a restore therefore decodes every row with the default value, i.e. the account that is
 *    currently bound, so restored data can only land in the importing account's own file;
 *  - the Room column, its index and its SQL default are unchanged.
 */


@Serializable
@Entity(
    tableName = "goals",
    indices = [Index(value = ["accountId"]), Index("isCompleted"), Index("isArchived")]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val horizon: GoalHorizon = GoalHorizon.MONTHLY,
    val targetDateIso: String? = null,
    val targetValue: Double? = null,
    val currentValue: Double = 0.0,
    val unit: String = "",
    val notes: String = "",
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("goalId")]
)
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "habits",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedGoalId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = PersonalTrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedTrackerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["accountId"]), Index("linkedGoalId"), Index("linkedTrackerId"), Index("isArchived"), Index("sortOrder")]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val category: String = "Discipline",
    val iconKey: String = "check",
    val colorKey: String = "ACCENT",
    val type: HabitType = HabitType.BOOLEAN,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    val scheduleDaysMask: Int = 0b1111111, // Mon=1 .. Sun=64
    val restDaysMask: Int = 0,
    val frequencyTarget: Int = 1,
    val intervalDays: Int = 2,
    val customDatesCsv: String = "",
    val startDateIso: String,
    val endDateIso: String? = null,
    val startTimeMinutes: Int? = null, // nullable 0..1439; null = untimed
    val durationMinutes: Int = 30,
    val reminderEnabled: Boolean = false,
    val reminderTimeMinutes: Int? = null, // minutes since midnight 0..1439
    val reminderMode: ReminderMode = ReminderMode.NONE,
    val isTopThree: Boolean = false,
    val notes: String = "",
    val linkedGoalId: Long? = null,
    val linkedTrackerId: Long? = null,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val emoji: String = "",
    val customColorHex: Long? = null,
    val reminderSoundUri: String = "",
    val reminderVibrationEnabled: Boolean = true,
    val streakProtectionEnabled: Boolean = true,
    val commitmentEnabled: Boolean = false,
    val commitmentText: String = "",
    val commitmentDeadlineDays: Int = 1,

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), 
        Index(value = ["habitId", "dateIso"], unique = true),
        Index(value = ["dateIso"])
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateIso: String,
    val state: HabitDayState,
    val recordedValue: Double = 0.0,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(tableName = "routines", indices = [Index(value = ["accountId"])])
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val scheduleDaysMask: Int = 0b1111111,
    val preferredTimeMinutes: Int? = null,
    val sequentialExecution: Boolean = true,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val guidedModeEnabled: Boolean = false,
    val autoNextStep: Boolean = true,
    val transitionCountdownSeconds: Int = 3,
    val stepSoundEnabled: Boolean = true,
    val stepHapticsEnabled: Boolean = true,

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "routine_habit_cross_ref",
    primaryKeys = ["routineId", "habitId"],
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("habitId")]
)
data class RoutineHabitCrossRef(
    val routineId: Long,
    val habitId: Long,
    val orderIndex: Int = 0,
    val stepDurationSeconds: Int? = null,
    val isTimedStep: Boolean = false,

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

data class RoutineWithHabits(
    @Embedded val routine: RoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = RoutineHabitCrossRef::class,
            parentColumn = "routineId",
            entityColumn = "habitId"
        )
    )
    val habits: List<HabitEntity>
)

data class GoalWithMilestones(
    @Embedded val goal: GoalEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "goalId"
    )
    val milestones: List<MilestoneEntity>
)

@Serializable
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedHabitId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedGoalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["accountId"]), Index("dateIso"), Index("isTopThree"), Index("linkedHabitId"), Index("linkedGoalId")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dateIso: String,
    val isTopThree: Boolean = false,
    val priorityOrder: Int = 0,
    val deadlineIso: String? = null,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val linkedHabitId: Long? = null,
    val linkedGoalId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "planner_blocks",
    indices = [Index(value = ["accountId"]), Index("dateIso"), Index("startMinutes")]
)
data class PlannerBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Deep Work",
    val notes: String = "",
    val dateIso: String,
    val startMinutes: Int, // 0..1439
    val endMinutes: Int,   // 1..1440
    val reminderEnabled: Boolean = false,
    val reminderOffsetMinutes: Int = 10,
    val recurrenceMask: Int = 0, // 0 = one-off; otherwise weekday bitmask
    val linkedHabitId: Long? = null,
    val linkedTaskId: Long? = null,
    val linkedGoalId: Long? = null,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["accountId"]), Index("dateIso"), Index("isDailyDebrief")]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val title: String = "",
    val content: String,
    val style: JournalStyle = JournalStyle.FREE_WRITING,
    val tagsCsv: String = "",
    val moodLevel: Int? = null, // 1..5 optional
    val promptUsed: String? = null,
    val isDailyDebrief: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "personal_trackers",
    indices = [Index(value = ["accountId"]), Index("key", unique = true)]
)
data class PersonalTrackerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String, // "mood", "sleep", "water", "energy", "screen_time", or custom slug
    val name: String,
    val unit: String,
    val dailyTarget: Double?,
    val minScale: Double = 0.0,
    val maxScale: Double = 10.0,
    val step: Double = 1.0,
    val isBuiltIn: Boolean = false,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "tracker_logs",
    foreignKeys = [
        ForeignKey(
            entity = PersonalTrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), 
        Index(value = ["trackerId", "dateIso"], unique = true),
        Index(value = ["dateIso"])
    ]
)
data class TrackerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackerId: Long,
    val dateIso: String,
    val value: Double,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "focus_sessions",
    indices = [Index(value = ["accountId"]), Index("dateIso"), Index("linkedHabitId"), Index("linkedGoalId")]
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val mode: FocusModeType,
    val phase: FocusSessionPhase = FocusSessionPhase.WORK,
    val plannedSeconds: Int,
    val elapsedSeconds: Int,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val completed: Boolean,
    val linkedHabitId: Long? = null,
    val linkedTaskId: Long? = null,
    val linkedGoalId: Long? = null,
    val linkedBlockId: Long? = null,
    val label: String = "",

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(tableName = "custom_templates", indices = [Index(value = ["accountId"])])
data class CustomTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val category: String,
    val payloadJson: String,
    val isBuiltInOverride: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "review_records",
    indices = [Index(value = ["accountId"]), Index(value = ["periodKey", "reviewType"], unique = true)]
)
data class ReviewRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val periodKey: String, // e.g., "2026-W50" or "2026-12"
    val reviewType: String, // "WEEKLY" or "MONTHLY"
    val summaryJson: String,
    val reflectionText: String = "",
    val nextPrioritiesText: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "reward_records",
    indices = [Index(value = ["accountId"]), 
        Index(value = ["milestoneId"]),
        Index(value = ["status"])
    ]
)
data class RewardRecordEntity(
    @PrimaryKey val rewardId: String,
    val milestoneId: String,
    val rewardType: RewardType,
    val entitlementTier: AccessTier? = null,
    val durationDays: Int = 0,
    val status: RewardLifecycleStatus = RewardLifecycleStatus.LOCKED,
    val earnedAtMillis: Long? = null,
    val claimedAtMillis: Long? = null,
    val activatedAtMillis: Long? = null,
    val expiresAtMillis: Long? = null,
    val verificationStatus: RewardVerificationStatus = RewardVerificationStatus.UNVERIFIED,
    val verificationProofId: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "inbox_items",
    indices = [Index(value = ["accountId"]), Index("isPinned"), Index("itemKind"), Index("createdAtMillis")]
)
data class InboxItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val note: String = "",
    val sourceType: InboxSourceType = InboxSourceType.MANUAL,
    val sourceLabel: String = "",
    val itemKind: InboxItemKind = InboxItemKind.THOUGHT,
    val isPinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "timetable_batches",
    indices = [Index(value = ["accountId"]), Index("isArchived"), Index("isPaused"), Index("createdAtMillis")]
)
data class TimetableBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val semesterLabel: String = "",
    val sourceType: TimetableInputSource = TimetableInputSource.MANUAL,
    val startDateIso: String,
    val endDateIso: String? = null,
    val isPaused: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "timetable_entries",
    foreignKeys = [
        ForeignKey(
            entity = TimetableBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("batchId"), Index("dayOfWeek"), Index("startMinutes"), Index("isArchived")]
)
data class TimetableEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val subject: String,
    val room: String = "",
    val instructor: String = "",
    val notes: String = "",
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val startMinutes: Int, // 0..1439
    val endMinutes: Int, // 1..1440
    val category: String = "Class",
    val effectiveFromDateIso: String,
    val effectiveUntilDateIso: String? = null,
    val reminderEnabled: Boolean = false,
    val reminderOffsetMinutes: Int = 10,
    val isPaused: Boolean = false,
    val isArchived: Boolean = false,
    val confidenceScore: Float = 1.0f,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "timetable_occurrence_overrides",
    foreignKeys = [
        ForeignKey(
            entity = TimetableEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), 
        Index(value = ["entryId", "dateIso"], unique = true),
        Index(value = ["dateIso"])
    ]
)
data class TimetableOccurrenceOverrideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long,
    val dateIso: String,
    val isSkipped: Boolean = false,
    val overrideSubject: String? = null,
    val overrideRoom: String? = null,
    val overrideInstructor: String? = null,
    val overrideStartMinutes: Int? = null,
    val overrideEndMinutes: Int? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "voice_journal_attachments",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("journalEntryId"), Index("dateIso"), Index("createdAtMillis")]
)
data class VoiceJournalAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journalEntryId: Long,
    val dateIso: String,
    val title: String = "Voice Note",
    val relativePath: String,
    val mimeType: String = "audio/mp4",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val isEncryptedFile: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "commitment_challenges",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), 
        Index(value = ["habitId", "missedDateIso"], unique = true),
        Index("status"),
        Index("missedDateIso")
    ]
)
data class CommitmentChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val habitNameSnapshot: String,
    val missedDateIso: String,
    val commitmentText: String,
    val deadlineDateIso: String? = null,
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, RESCHEDULED, DISMISSED
    val reminderSent: Boolean = false,
    val triggeredAtMillis: Long = System.currentTimeMillis(),
    val resolvedAtMillis: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "guided_program_enrollments",
    indices = [Index(value = ["accountId"]), Index("programId"), Index("status"), Index("startedAtMillis")]
)
data class GuidedProgramEnrollmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: String,
    val status: String = "ACTIVE", // ACTIVE, PAUSED, COMPLETED, LEFT
    val startDateIso: String,
    val durationDays: Int = 30,
    val currentDayIndex: Int = 1,
    val dailyTargetScalePercent: Int = 100,
    val linkedHabitIdsCsv: String = "",
    val completedDaysCsv: String = "",
    val skippedDaysCsv: String = "",
    val recoveryDaysCsv: String = "",
    val weeklyReflectionsJson: String = "{}",
    val startedAtMillis: Long = System.currentTimeMillis(),
    val pausedAtMillis: Long? = null,
    val completedAtMillis: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "reward_ledger",
    indices = [Index(value = ["accountId"]), Index("dateIso"), Index("sourceType"), Index("isRevoked")]
)
data class RewardLedgerEntryEntity(
    @PrimaryKey val ledgerKey: String,
    val dateIso: String,
    val sourceType: String, // BASE_XP, VARIABLE_BONUS, PROGRAM_COMPLETION (plus legacy historical rows)
    val xpDelta: Int = 0,
    val rarityTier: String? = null,
    val bonusQuoteId: Int? = null,
    val achievementId: String? = null,
    val cosmeticId: String? = null,
    val isRevoked: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "book_reading_states",
    indices = [Index(value = ["accountId"]), Index("isFavourite"), Index("isCompleted"), Index("lastOpenedAtMillis")]
)
data class BookReadingStateEntity(
    @PrimaryKey val bookId: String,
    val isFavourite: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val lastOpenedAtMillis: Long? = null,
    val readingDepth: String = "STANDARD",
    val anchorSectionId: String = "",
    val anchorParagraphIndex: Int = 0,
    val anchorCharOffset: Int = 0,
    val progressPercent: Float = 0f,
    val totalReadingSeconds: Long = 0L,
    val lastContentVersion: Int = 1,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "book_highlights",
    indices = [Index(value = ["accountId"]), Index("bookId"), Index("createdAtMillis")]
)
data class BookHighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val contentVersion: Int = 1,
    val sectionId: String,
    val paragraphIndex: Int = 0,
    val startOffset: Int = 0,
    val endOffset: Int = 0,
    val selectedText: String,
    val note: String = "",
    val colorKey: String = "YELLOW",
    val isAnchoredValid: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "book_bookmarks",
    indices = [Index(value = ["accountId"]), Index("bookId"), Index("createdAtMillis")]
)
data class BookBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val contentVersion: Int = 1,
    val sectionId: String,
    val paragraphIndex: Int = 0,
    val charOffset: Int = 0,
    val title: String = "",
    val previewSnippet: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "book_reading_sessions",
    indices = [Index(value = ["accountId"]), Index("bookId"), Index("dateIso"), Index("startedAtMillis")]
)
data class BookReadingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val dateIso: String,
    val durationSeconds: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long,

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "book_applied_actions",
    indices = [Index(value = ["accountId"]), 
        Index(value = ["bookId", "lessonKey"], unique = true),
        Index("bookId"),
        Index("createdAtMillis")
    ]
)
data class BookAppliedActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val sectionId: String,
    val lessonKey: String,
    val actionType: String,
    val targetEntityId: Long? = null,
    val titleSnapshot: String,
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

// --- P1-B10.2A Digital Diary & Stationery Entities (Room v9) ---

@Serializable
@Entity(
    tableName = "diary_notebooks",
    indices = [Index(value = ["accountId"]), 
        Index("slug"),
        Index("isFavorite"),
        Index("isPinned"),
        Index("isArchived"),
        Index("isTrashed"),
        Index("lastActivityAtMillis")
    ]
)
data class DiaryNotebookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slug: String = "",
    val title: String,
    val subtitle: String = "",
    val coverId: String = "cover_01_classic_black_leather",
    val customCoverPath: String = "",
    val customCoverConfigJson: String = "{}",
    val appearanceJson: String = "{}",
    val ribbonColorHex: Long = 0xFF9F1D2E,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAtMillis: Long? = null,
    val isLocked: Boolean = false,
    val autoRelockMinutes: Int = 5,
    val lastOpenedEntryId: Long? = null,
    val lastOpenedCharOffset: Int = 0,
    val lastActivityAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "diary_entry_meta",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), 
        Index("notebookId"),
        Index("isFavorite"),
        Index("isBookmarked"),
        Index("isPinned"),
        Index("isArchived"),
        Index("isTrashed")
    ]
)
data class DiaryEntryMetaEntity(
    @PrimaryKey val journalEntryId: Long,
    val notebookId: Long = 1L,
    val weatherCode: String = "",
    val moodIntensity: Int? = null,
    val isFavorite: Boolean = false,
    val isBookmarked: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAtMillis: Long? = null,
    val writingGoalWords: Int = 0,
    val templateId: String = "",
    val sourceBookId: String = "",
    val sourceBookTitle: String = "",
    val sourceHighlightText: String = "",
    val linkedHabitId: Long? = null,
    val linkedTaskId: Long? = null,
    val linkedGoalId: Long? = null,
    val linkedFocusSessionId: Long? = null,
    val linkedRoutineId: Long? = null,
    val linkedProgramId: String = "",
    val lastCursorOffset: Int = 0,
    val lastReadPageAnchorOffset: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "diary_attachments",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("journalEntryId"), Index("sortOrder"), Index("createdAtMillis")]
)
data class DiaryAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journalEntryId: Long,
    val kind: String = "PHOTO", // "PHOTO" or "POLAROID"
    val relativePath: String,
    val caption: String = "",
    val rotationDegrees: Float = 0f,
    val cropJson: String = "{}",
    val sortOrder: Int = 0,
    val sizeBytes: Long = 0L,
    val isEncryptedFile: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "diary_decorations",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("journalEntryId"), Index("decorationType")]
)
data class DiaryDecorationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journalEntryId: Long,
    val decorationType: String, // STICKER, WASHI_TAPE, STICKY_NOTE, PAPER_CLIP, CORNER, DATE_STAMP
    val assetKey: String,
    val textContent: String = "",
    val posXFraction: Float = 0.5f,
    val posYFraction: Float = 0.15f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val zIndex: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "diary_sketches",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("journalEntryId"), Index("pageIndex")]
)
data class DiarySketchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journalEntryId: Long,
    val title: String = "Sketch Page",
    val pageIndex: Int = 0,
    val strokesJson: String = "[]",
    val canvasAspectRatio: Float = 0.75f,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "diary_bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = DiaryNotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId"]), Index("notebookId"), Index("journalEntryId")]
)
data class DiaryBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val journalEntryId: Long,
    val label: String = "",
    val charOffset: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "diary_templates",
    indices = [Index(value = ["accountId"]), Index("category"), Index("notebookId")]
)
data class DiaryTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String = "",
    val category: String = "CUSTOM",
    val promptsJson: String = "[]",
    val bodyTemplate: String = "",
    val defaultStyleName: String = "FREE_WRITING",
    val isBuiltIn: Boolean = false,
    val isPremium: Boolean = false,
    val notebookId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)

@Serializable
@Entity(
    tableName = "diary_drafts",
    indices = [Index(value = ["accountId"]), Index("journalEntryId"), Index("notebookId"), Index("updatedAtMillis")]
)
data class DiaryDraftEntity(
    @PrimaryKey val draftKey: String,
    val journalEntryId: Long = 0L,
    val notebookId: Long = 1L,
    val dateIso: String,
    val title: String = "",
    val content: String = "",
    val tagsCsv: String = "",
    val moodLevel: Int? = null,
    val moodIntensity: Int? = null,
    val weatherCode: String = "",
    val styleName: String = "FREE_WRITING",
    val cursorOffset: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @androidx.room.ColumnInfo(defaultValue = "UNCLAIMED_LOCAL")
    @Transient
    val accountId: String = AccountScope.currentAccountId
)



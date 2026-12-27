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

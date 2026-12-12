package Com.Evorez.executing.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.WeeklyMetrics
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "habits",
    indices = [Index("isArchived"), Index("sortOrder"), Index("createdAtEpochDay")],
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val icon: String = "•",
    val sortOrder: Int = 0,
    val cellMode: String = HabitCellMode.CHECK_CROSS,
    val targetHint: String = "",
    val isArchived: Boolean = false,
    val createdAtEpochDay: Long = 0L,
    /** Extra bookkeeping keeps archived habits visible in the month they were archived. */
    val archivedAtEpochDay: Long? = null,
    /** TIME_OR_VALUE habits can open the compact value keypad on a single tap. */
    val valueFirst: Boolean = false,
)

@Serializable
@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("epochDay"), Index("habitId", "epochDay")],
)
data class HabitLogEntity(
    val habitId: Long,
    val epochDay: Long,
    val status: String,
    val shortValue: String = "",
)

@Serializable
@Entity(
    tableName = "time_block_templates",
    indices = [Index("isWeekend", "sortOrder")],
)
data class TimeBlockTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isWeekend: Boolean,
    val startTime: String,
    val endTime: String,
    val title: String,
    val colorTag: String,
    val sortOrder: Int,
)

@Serializable
@Entity(tableName = "daily_time_blocks", indices = [Index("epochDay", "sortOrder")])
data class DailyTimeBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val startTime: String,
    val endTime: String,
    val title: String,
    val colorTag: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
@Entity(tableName = "daily_tasks", indices = [Index("epochDay", "slotType")])
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val slotType: String,
    val title: String = "",
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
@Entity(tableName = "daily_notes")
data class DailyNoteEntity(
    @PrimaryKey val epochDay: Long,
    val notesText: String = "",
    val moodScore: Int? = null,
    val sleepHours: Double? = null,
    val waterGlasses: Int = 0,
)

@Serializable
@Entity(tableName = "weekly_reviews", primaryKeys = ["isoYear", "isoWeek"])
data class WeeklyReviewEntity(
    val isoYear: Int,
    val isoWeek: Int,
    val workedWell: String = "",
    val challenges: String = "",
    val nextWeekFocus: String = "",
    val customMetricsJson: String = WeeklyMetrics.DEFAULT_JSON,
)

@Serializable
@Entity(tableName = "goals", indices = [Index("scope", "yearMonth", "sortOrder")])
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scope: String,
    val yearMonth: String = "",
    val title: String,
    val targetValue: Double? = null,
    val currentValue: Double? = null,
    val unit: String = "",
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
)

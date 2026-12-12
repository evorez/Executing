package Com.Evorez.executing.core

import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.GoalEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.data.TimeBlockTemplateEntity
import Com.Evorez.executing.data.WeeklyReviewEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

@Serializable
data class SettingsSnapshot(
    val themeMode: String = ThemeMode.PAPER,
    val fontStyle: String = AppFontStyle.MODERN,
    val textSize: String = AppTextSize.DEFAULT,
    val habitViewMode: String = HabitViewMode.SPLIT,
    val moodScale: String = MoodScale.CLEAN_5,
    val moodLabelsJson: String = MoodLabels.DEFAULT_JSON,
    val waterGoal: Int = 8,
    val sleepTarget: Double = 8.0,
    val autoMarkWaterHabit: Boolean = true,
    val spreadMode: Boolean = true,
    val onboardingDone: Boolean = false,
    val quoteText: String = PresetQuotes.WAKE_UP,
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val secureFlag: Boolean = false,
    val morningReminderEnabled: Boolean = false,
    val morningHour: Int = 7,
    val morningMinute: Int = 0,
    val nightReminderEnabled: Boolean = false,
    val nightHour: Int = 21,
    val nightMinute: Int = 30,
    val defaultWeeklyCountersJson: String = WeeklyMetrics.DEFAULT_JSON,
    val dailyIntentionDay: Long = 0L,
    val dailyIntentionText: String = "",
    val focusDay: Long = 0L,
    val focusMinutes: Int = 0,
    val focusSessions: Int = 0,
    /** Null means a pre-visual-settings backup; importing it leaves the current visual theme untouched. */
    val uiSettings: UiSettings? = null,
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMilli: Long = 0L,
    val settings: SettingsSnapshot = SettingsSnapshot(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val timeBlockTemplates: List<TimeBlockTemplateEntity> = emptyList(),
    val dailyTimeBlocks: List<DailyTimeBlockEntity> = emptyList(),
    val dailyTasks: List<DailyTaskEntity> = emptyList(),
    val dailyNotes: List<DailyNoteEntity> = emptyList(),
    val weeklyReviews: List<WeeklyReviewEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
) {
    val recordCount: Int
        get() = habits.size + habitLogs.size + timeBlockTemplates.size + dailyTimeBlocks.size +
            dailyTasks.size + dailyNotes.size + weeklyReviews.size + goals.size
}

object BackupCodec {
    const val SCHEMA_VERSION = 1

    fun encode(payload: BackupPayload): String = LedgerJson.encodeToString(payload)

    fun decode(json: String): BackupPayload {
        val payload = LedgerJson.decodeFromString<BackupPayload>(json)
        require(payload.schemaVersion <= SCHEMA_VERSION) {
            "This backup was created by a newer EXECUTING version (${payload.schemaVersion})."
        }
        return payload
    }

    /** Export time is metadata; stripping it makes round-trip equality deterministic. */
    fun withoutExportTime(payload: BackupPayload): BackupPayload = payload.copy(exportedAtEpochMilli = 0L)
}

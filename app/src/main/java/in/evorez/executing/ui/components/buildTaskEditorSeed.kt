package `in`.evorez.executing.ui.components

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType

internal data class TaskEditorSeed(
    val name: String,
    val scheduleType: ScheduleType,
    val startDateIso: String,
    val frequencyTarget: Int,
    val hourlyIntervalHours: Int,
    val startTimeMinutes: Int?,
    val reminderTimeMinutes: Int?,
    val durationMinutes: Int,
    val reminderMode: ReminderMode,
    val isTopThree: Boolean,
    val category: String,
    val iconKey: String,
    val emoji: String,
    val colorKey: String,
    val customColorHex: Long?,
    val reminderSoundUri: String,
    val reminderVibrationEnabled: Boolean,
    val streakProtectionEnabled: Boolean,
    val commitmentEnabled: Boolean,
    val commitmentText: String,
    val commitmentDeadlineDays: Int,
    val type: HabitType,
    val targetStr: String,
    val unit: String,
    val description: String,
    val linkedGoalId: Long?,
    val linkedTrackerId: Long?,
    val persistedHabitId: Long?
)

internal fun buildTaskEditorSeed(
    initial: HabitEntity?,
    defaultDateIso: String,
    defaultScheduleType: ScheduleType,
    defaultStartMinutes: Int?,
    defaultTopThree: Boolean
): TaskEditorSeed {
    if (initial == null) {
        return TaskEditorSeed(
            name = "",
            scheduleType = defaultScheduleType,
            startDateIso = defaultDateIso,
            frequencyTarget = 3,
            hourlyIntervalHours = 2,
            startTimeMinutes = defaultStartMinutes,
            reminderTimeMinutes = null,
            durationMinutes = 30,
            reminderMode = ReminderMode.NONE,
            isTopThree = defaultTopThree,
            category = "Discipline",
            iconKey = "",
            emoji = "",
            colorKey = "",
            customColorHex = null,
            reminderSoundUri = "",
            reminderVibrationEnabled = true,
            streakProtectionEnabled = true,
            commitmentEnabled = false,
            commitmentText = "",
            commitmentDeadlineDays = 2,
            type = HabitType.BOOLEAN,
            targetStr = "1",
            unit = "",
            description = "",
            linkedGoalId = null,
            linkedTrackerId = null,
            persistedHabitId = null
        )
    }
    val mode = when {
        initial.reminderMode != ReminderMode.NONE -> initial.reminderMode
        initial.reminderEnabled -> ReminderMode.NOTIFICATION
        else -> ReminderMode.NONE
    }
    val tVal = initial.targetValue
    val tStr = if (tVal % 1.0 == 0.0) tVal.toInt().toString() else tVal.toString()
    return TaskEditorSeed(
        name = initial.name,
        scheduleType = initial.scheduleType,
        startDateIso = initial.startDateIso,
        frequencyTarget = initial.frequencyTarget.coerceIn(1, 7),
        hourlyIntervalHours = initial.intervalDays.coerceIn(1, 12),
        startTimeMinutes = initial.startTimeMinutes ?: defaultStartMinutes,
        reminderTimeMinutes = initial.reminderTimeMinutes,
        durationMinutes = initial.durationMinutes.coerceIn(15, 720),
        reminderMode = mode,
        isTopThree = initial.isTopThree,
        category = initial.category,
        iconKey = initial.iconKey,
        emoji = initial.emoji,
        colorKey = initial.colorKey,
        customColorHex = initial.customColorHex,
        reminderSoundUri = initial.reminderSoundUri,
        reminderVibrationEnabled = initial.reminderVibrationEnabled,
        streakProtectionEnabled = initial.streakProtectionEnabled,
        commitmentEnabled = initial.commitmentEnabled,
        commitmentText = initial.commitmentText,
        commitmentDeadlineDays = initial.commitmentDeadlineDays.coerceIn(1, 7),
        type = initial.type,
        targetStr = tStr,
        unit = initial.unit,
        description = initial.description,
        linkedGoalId = initial.linkedGoalId,
        linkedTrackerId = initial.linkedTrackerId,
        persistedHabitId = initial.id.takeIf { it > 0L }
    )
}

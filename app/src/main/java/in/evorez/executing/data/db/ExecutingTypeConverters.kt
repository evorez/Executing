package `in`.evorez.executing.data.db

import androidx.room.TypeConverter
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

class ExecutingTypeConverters {
    @TypeConverter fun fromHabitType(v: HabitType): String = v.name
    @TypeConverter fun toHabitType(v: String): HabitType = HabitType.valueOf(v)

    @TypeConverter fun fromScheduleType(v: ScheduleType): String = v.name
    @TypeConverter fun toScheduleType(v: String): ScheduleType = ScheduleType.valueOf(v)

    @TypeConverter fun fromHabitDayState(v: HabitDayState): String = v.name
    @TypeConverter fun toHabitDayState(v: String): HabitDayState = HabitDayState.valueOf(v)

    @TypeConverter fun fromGoalHorizon(v: GoalHorizon): String = v.name
    @TypeConverter fun toGoalHorizon(v: String): GoalHorizon = GoalHorizon.valueOf(v)

    @TypeConverter fun fromFocusModeType(v: FocusModeType): String = v.name
    @TypeConverter fun toFocusModeType(v: String): FocusModeType = FocusModeType.valueOf(v)

    @TypeConverter fun fromFocusSessionPhase(v: FocusSessionPhase): String = v.name
    @TypeConverter fun toFocusSessionPhase(v: String): FocusSessionPhase = FocusSessionPhase.valueOf(v)

    @TypeConverter fun fromJournalStyle(v: JournalStyle): String = v.name
    @TypeConverter fun toJournalStyle(v: String): JournalStyle = JournalStyle.valueOf(v)

    @TypeConverter fun fromReminderMode(v: ReminderMode): String = v.name
    @TypeConverter fun toReminderMode(v: String): ReminderMode =
        runCatching { ReminderMode.valueOf(v) }.getOrDefault(ReminderMode.NONE)

    @TypeConverter fun fromRewardType(v: RewardType): String = v.name
    @TypeConverter fun toRewardType(v: String): RewardType =
        runCatching { RewardType.valueOf(v) }.getOrDefault(RewardType.BADGE)

    @TypeConverter fun fromRewardLifecycleStatus(v: RewardLifecycleStatus): String = v.name
    @TypeConverter fun toRewardLifecycleStatus(v: String): RewardLifecycleStatus =
        runCatching { RewardLifecycleStatus.valueOf(v) }.getOrDefault(RewardLifecycleStatus.LOCKED)

    @TypeConverter fun fromAccessTier(v: AccessTier?): String? = v?.name
    @TypeConverter fun toAccessTier(v: String?): AccessTier? =
        v?.let { runCatching { AccessTier.valueOf(it) }.getOrNull() }

    @TypeConverter fun fromRewardVerificationStatus(v: RewardVerificationStatus): String = v.name
    @TypeConverter fun toRewardVerificationStatus(v: String): RewardVerificationStatus =
        runCatching { RewardVerificationStatus.valueOf(v) }.getOrDefault(RewardVerificationStatus.UNVERIFIED)

    @TypeConverter fun fromInboxSourceType(v: InboxSourceType): String = v.name
    @TypeConverter fun toInboxSourceType(v: String): InboxSourceType =
        runCatching { InboxSourceType.valueOf(v) }.getOrDefault(InboxSourceType.MANUAL)

    @TypeConverter fun fromInboxItemKind(v: InboxItemKind): String = v.name
    @TypeConverter fun toInboxItemKind(v: String): InboxItemKind =
        runCatching { InboxItemKind.valueOf(v) }.getOrDefault(InboxItemKind.THOUGHT)

    @TypeConverter fun fromTimetableInputSource(v: TimetableInputSource): String = v.name
    @TypeConverter fun toTimetableInputSource(v: String): TimetableInputSource =
        runCatching { TimetableInputSource.valueOf(v) }.getOrDefault(TimetableInputSource.MANUAL)
}

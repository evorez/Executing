package `in`.evorez.executing.data.db

import androidx.room.TypeConverter
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.GoalHorizon
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ScheduleType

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
}

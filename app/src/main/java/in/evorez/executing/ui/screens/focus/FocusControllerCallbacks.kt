package `in`.evorez.executing.ui.screens.focus

import androidx.compose.material.icons.outlined.Schedule
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase

@androidx.compose.runtime.Immutable
data class FocusControllerCallbacks(
    val plannerBlocks: List<PlannerBlockEntity> = emptyList(),
    val onStartOrResume: (FocusModeType, FocusSessionPhase, Int, Long?, Long?, Long?, String) -> Unit,
    val onPause: () -> Unit,
    val onFinish: (completed: Boolean, updateLinkedHabit: Boolean, completeLinkedTask: Boolean) -> Unit,
    val onCancel: () -> Unit,
    val onExtendFocus: (Int) -> Unit,
    val onSkipBreak: () -> Unit,
    val onSelectProfile: (FocusProfile) -> Unit,
    val onSetDefaultProfile: (String) -> Unit = {},
    val onSaveProfile: (FocusProfile) -> Unit,
    val onDeleteProfile: (String) -> Unit,
    val onSaveSchedule: (FocusScheduleRule) -> Unit,
    val onDeleteSchedule: (String) -> Unit,
    val onSkipScheduleToday: (String) -> Unit = {},
    val onSetAmbientSound: (FocusAmbientSound, Float) -> Unit,
    val onShowToast: (String) -> Unit = {}
)

internal enum class FocusSectionTab(val label: String) {
    TIMER("Focus"),
    ANALYTICS("Insights"),
    PROFILES("Profiles"),
    SCHEDULES("Schedule")
}

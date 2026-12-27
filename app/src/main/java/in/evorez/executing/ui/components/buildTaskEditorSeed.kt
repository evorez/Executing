package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import `in`.evorez.executing.domain.engine.formatTime12Hour
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.AccountabilityCommitmentConfig
import `in`.evorez.executing.domain.engine.AccountabilityKind
import `in`.evorez.executing.domain.engine.AccountabilityPresetCatalog
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.LinkConflictSummary
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable

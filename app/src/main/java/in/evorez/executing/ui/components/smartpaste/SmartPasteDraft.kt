package `in`.evorez.executing.ui.components.smartpaste

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import java.util.concurrent.atomic.AtomicLong
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.domain.engine.CompletedHandlingMode
import `in`.evorez.executing.domain.engine.DuplicateHandlingMode
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.SmartPasteCandidate
import `in`.evorez.executing.domain.engine.SmartPasteDetectedFormat
import `in`.evorez.executing.domain.engine.SmartPasteParseGuard
import `in`.evorez.executing.domain.engine.SmartPasteParseResult
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.domain.engine.SmartPasteSeparatorMode
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.theme.ExecutingRadii
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class SmartPasteImportAction(val label: String) {
    ADD_AS_TASKS("Add as Tasks"),
    SAVE_TO_INBOX("Save to Brain Dump Inbox"),
    SAVE_AS_TEMPLATE("Save as Reusable Template"),
    SAVE_TEMPLATE_AND_ADD("Save Template & Add Tasks")
}

data class SmartPasteDraft(
    val rawText: String = "",
    val separatorMode: SmartPasteSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
    val customSeparator: String = "",
    val duplicateMode: DuplicateHandlingMode = DuplicateHandlingMode.KEEP_ALL,
    val completedMode: CompletedHandlingMode = CompletedHandlingMode.IMPORT_AS_PENDING,
    val importAction: SmartPasteImportAction = SmartPasteImportAction.ADD_AS_TASKS,
    val templateName: String = "",
    val templateDescription: String = "",
    val bulkCategory: String = "General",
    val bulkSchedule: ScheduleType = ScheduleType.ONCE,
    val bulkDateIso: String = LocalDate.now().toString(),
    val bulkTimeMinutes: Int? = null,
    val bulkReminderMode: ReminderMode = ReminderMode.NONE,
    val bulkIsTopThree: Boolean = false,
    val candidates: List<SmartPasteCandidate> = emptyList(),
    val isInPreview: Boolean = false
)

internal enum class SmartPasteStep {
    INPUT,
    PREVIEW
}

internal val BulkCategories = listOf(
    "General", "Discipline", "Work", "Study", "Health", "Fitness", "Mindfulness", "Planning"
)

internal val BulkSchedules = listOf(
    ScheduleType.ONCE to "One-time",
    ScheduleType.DAILY to "Daily",
    ScheduleType.WEEKLY_FREQUENCY to "Weekly",
    ScheduleType.MONTHLY_FREQUENCY to "Monthly"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable

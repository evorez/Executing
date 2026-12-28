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

private enum class SmartPasteStep {
    INPUT,
    PREVIEW
}

private val BulkCategories = listOf(
    "General", "Discipline", "Work", "Study", "Health", "Fitness", "Mindfulness", "Planning"
)

private val BulkSchedules = listOf(
    ScheduleType.ONCE to "One-time",
    ScheduleType.DAILY to "Daily",
    ScheduleType.WEEKLY_FREQUENCY to "Weekly",
    ScheduleType.MONTHLY_FREQUENCY to "Monthly"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartPasteSheet(
    activeHabits: List<HabitEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    initialDateIso: String = LocalDate.now().toString(),
    initialAction: SmartPasteImportAction = SmartPasteImportAction.ADD_AS_TASKS,
    maxActiveTasksLimit: Int? = null,
    initialDraft: SmartPasteDraft? = null,
    onDraftChanged: (SmartPasteDraft?) -> Unit = {},
    onDismiss: () -> Unit,
    onSaveToInbox: ((titles: List<String>, onDone: (Boolean, String?) -> Unit) -> Unit)? = null,
    onSubmit: (
        titles: List<String>,
        bulkSettings: SmartPasteBulkSettings,
        saveAsTemplate: Boolean,
        importAsTasks: Boolean,
        templateName: String,
        templateDescription: String,
        onDone: (Boolean, String?) -> Unit
    ) -> Unit
) {
    val tokens = rememberSmartPasteTokens()
    val haptics = LocalExecutingHaptics.current
    val clipboardManager = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }

    var step by remember {
        mutableStateOf(
            if (initialDraft?.isInPreview == true && initialDraft.candidates.isNotEmpty()) {
                SmartPasteStep.PREVIEW
            } else {
                SmartPasteStep.INPUT
            }
        )
    }
    var rawText by remember { mutableStateOf(initialDraft?.rawText ?: "") }
    var separatorMode by remember { mutableStateOf(initialDraft?.separatorMode ?: SmartPasteSeparatorMode.AUTO_DETECT) }
    var customSeparator by remember { mutableStateOf(initialDraft?.customSeparator ?: "") }
    var nextIdSeed by remember { mutableLongStateOf(10_000L + (initialDraft?.candidates?.size ?: 0)) }

    // Bulk settings (Phase 5 defaults, collapsed by default)
    var bulkExpanded by remember { mutableStateOf(false) }
    var bulkCategory by remember { mutableStateOf(initialDraft?.bulkCategory ?: "General") }
    var bulkSchedule by remember { mutableStateOf(initialDraft?.bulkSchedule ?: ScheduleType.ONCE) }
    var bulkDateIso by remember(initialDateIso) {
        mutableStateOf(
            initialDraft?.bulkDateIso
                ?: runCatching { LocalDate.parse(initialDateIso).toString() }.getOrDefault(today.toString())
        )
    }
    var bulkTimeMinutes by remember { mutableStateOf(initialDraft?.bulkTimeMinutes) }
    var bulkReminderMode by remember { mutableStateOf(initialDraft?.bulkReminderMode ?: ReminderMode.NONE) }
    var bulkIsTopThree by remember { mutableStateOf(initialDraft?.bulkIsTopThree ?: false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Preview list & policies
    var candidates by remember { mutableStateOf(initialDraft?.candidates ?: emptyList()) }
    var duplicateMode by remember { mutableStateOf(initialDraft?.duplicateMode ?: DuplicateHandlingMode.KEEP_ALL) }
    var completedMode by remember { mutableStateOf(initialDraft?.completedMode ?: CompletedHandlingMode.IMPORT_AS_PENDING) }
    var importAction by remember(initialAction) { mutableStateOf(initialDraft?.importAction ?: initialAction) }
    var templateName by remember { mutableStateOf(initialDraft?.templateName ?: "") }
    var templateDescription by remember { mutableStateOf(initialDraft?.templateDescription ?: "") }

    var editingItemId by remember { mutableStateOf<Long?>(null) }
    var editingDraft by remember { mutableStateOf("") }
    var splitDialogItem by remember { mutableStateOf<SmartPasteCandidate?>(null) }
    var customSplitDelimiter by remember { mutableStateOf("") }
    var showSkippedDialog by remember { mutableStateOf(false) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val targetDate = remember(bulkDateIso) {
        runCatching { LocalDate.parse(bulkDateIso) }.getOrDefault(today)
    }
    val scheduledOnTargetDate = remember(activeHabits, targetDate) {
        SmartPasteParser.scheduledNamesNormalizedForDate(activeHabits, targetDate)
    }

    val parseScope = rememberCoroutineScope()
    val parseGeneration = remember { AtomicLong(0L) }
    var previewJob by remember { mutableStateOf<Job?>(null) }
    var isParsing by remember { mutableStateOf(false) }
    var clearedOrSubmitted by remember { mutableStateOf(false) }
    var liveParse by remember {
        mutableStateOf(
            SmartPasteParseResult(
                items = emptyList(),
                detectedFormat = SmartPasteDetectedFormat.EMPTY,
                completedSourceCount = 0,
                internalDuplicateCount = 0,
                ignoredLinesCount = 0
            )
        )
    }

    LaunchedEffect(rawText, separatorMode, customSeparator, scheduledOnTargetDate) {
        val requestGen = parseGeneration.incrementAndGet()
        val snapshotText = rawText
        val snapshotMode = separatorMode
        val snapshotCustom = customSeparator
        val snapshotScheduled = scheduledOnTargetDate
        if (snapshotText.isBlank()) {
            isParsing = false
            liveParse = SmartPasteParseResult(
                items = emptyList(),
                detectedFormat = SmartPasteDetectedFormat.EMPTY,
                completedSourceCount = 0,
                internalDuplicateCount = 0,
                ignoredLinesCount = 0
            )
            return@LaunchedEffect
        }
        isParsing = true
        delay(150L)
        val parsed = withContext(Dispatchers.Default) {
            SmartPasteParser.parse(
                rawText = snapshotText,
                separatorMode = snapshotMode,
                customSeparator = snapshotCustom,
                existingScheduledNamesNormalized = snapshotScheduled,
                startingId = 1L
            )
        }
        if (SmartPasteParseGuard.shouldAcceptResult(
                requestGeneration = requestGen,
                latestGeneration = parseGeneration.get(),
                requestRawText = snapshotText,
                currentRawText = rawText,
                requestSeparatorMode = snapshotMode,
                currentSeparatorMode = separatorMode,
                requestCustomSeparator = snapshotCustom,
                currentCustomSeparator = customSeparator
            )
        ) {
            liveParse = parsed
            isParsing = false
        }
    }

    fun applyPoliciesToList(
        list: List<SmartPasteCandidate>,
        dupPolicy: DuplicateHandlingMode,
        compPolicy: CompletedHandlingMode
    ): List<SmartPasteCandidate> {
        val withFlags = SmartPasteParser.recomputeDuplicateFlags(list, scheduledOnTargetDate)
        return withFlags.map { item ->
            if (item.skipReason == "Removed") {
                item
            } else if (compPolicy == CompletedHandlingMode.SKIP_COMPLETED && item.wasCompletedInSource) {
                item.copy(isSelected = false, isSkipped = true, skipReason = "Completed in source")
            } else if (dupPolicy == DuplicateHandlingMode.SKIP_SUGGESTED &&
                (item.duplicateInPaste || item.duplicateOnTargetDate)
            ) {
                val reason = if (item.duplicateOnTargetDate) "Already on date" else "Duplicate in paste"
                item.copy(isSelected = false, isSkipped = true, skipReason = reason)
            } else {
                val restored = item.isSkipped &&
                    (item.skipReason == "Completed in source" ||
                        item.skipReason == "Already on date" ||
                        item.skipReason == "Duplicate in paste")
                if (restored) {
                    item.copy(isSelected = true, isSkipped = false, skipReason = null)
                } else {
                    item
                }
            }
        }
    }

    fun enterPreview() {
        previewJob?.cancel()
        val requestGen = parseGeneration.incrementAndGet()
        val snapshotText = rawText
        val snapshotMode = separatorMode
        val snapshotCustom = customSeparator
        val snapshotScheduled = scheduledOnTargetDate
        val snapshotDupMode = duplicateMode
        val snapshotCompMode = completedMode
        previewJob = parseScope.launch {
            isParsing = true
            val fresh = withContext(Dispatchers.Default) {
                SmartPasteParser.parse(
                    rawText = snapshotText,
                    separatorMode = snapshotMode,
                    customSeparator = snapshotCustom,
                    existingScheduledNamesNormalized = snapshotScheduled,
                    startingId = nextIdSeed
                )
            }
            if (!SmartPasteParseGuard.shouldAcceptResult(
                    requestGeneration = requestGen,
                    latestGeneration = parseGeneration.get(),
                    requestRawText = snapshotText,
                    currentRawText = rawText,
                    requestSeparatorMode = snapshotMode,
                    currentSeparatorMode = separatorMode,
                    requestCustomSeparator = snapshotCustom,
                    currentCustomSeparator = customSeparator
                )
            ) {
                return@launch
            }
            isParsing = false
            if (fresh.limitExceededMessage != null) {
                errorBanner = fresh.limitExceededMessage
                return@launch
            }
            val policyApplied = withContext(Dispatchers.Default) {
                applyPoliciesToList(fresh.items, snapshotDupMode, snapshotCompMode)
            }
            if (!SmartPasteParseGuard.shouldAcceptResult(
                    requestGeneration = requestGen,
                    latestGeneration = parseGeneration.get(),
                    requestRawText = snapshotText,
                    currentRawText = rawText,
                    requestSeparatorMode = snapshotMode,
                    currentSeparatorMode = separatorMode,
                    requestCustomSeparator = snapshotCustom,
                    currentCustomSeparator = customSeparator
                )
            ) {
                return@launch
            }
            nextIdSeed += fresh.items.size + 10L
            candidates = policyApplied
            editingItemId = null
            errorBanner = null
            step = SmartPasteStep.PREVIEW
        }
    }

    val visibleItems = remember(candidates) { candidates.filter { !it.isSkipped } }
    val skippedItems = remember(candidates) { candidates.filter { it.isSkipped } }
    val selectedVisibleItems = remember(visibleItems) { visibleItems.filter { it.isSelected && it.title.isNotBlank() } }
    val selectedCount = selectedVisibleItems.size
    val allVisibleSelected = visibleItems.isNotEmpty() && visibleItems.all { it.isSelected }
    val hasAnyDuplicates = remember(candidates) {
        candidates.any { it.duplicateInPaste || it.duplicateOnTargetDate }
    }
    val hasCompletedItems = remember(candidates) {
        candidates.any { it.wasCompletedInSource }
    }

    val remainingSlots = remember(maxActiveTasksLimit, activeHabits) {
        maxActiveTasksLimit?.let { (it - activeHabits.size).coerceAtLeast(0) }
    }
    val existingTopThreeOnDate = remember(activeHabits, allTasks, targetDate, bulkDateIso) {
        val habitsTop = activeHabits.count {
            it.isTopThree && HabitScheduleEngine.isScheduledOn(it, targetDate)
        }
        val standaloneTasksTop = allTasks.count {
            it.dateIso == bulkDateIso && it.isTopThree && it.linkedHabitId == null
        }
        habitsTop + standaloneTasksTop
    }
    val remainingTopThreeSlots = (3 - existingTopThreeOnDate).coerceAtLeast(0)
    val needsTasks = importAction == SmartPasteImportAction.ADD_AS_TASKS ||
        importAction == SmartPasteImportAction.SAVE_TEMPLATE_AND_ADD
    val needsTemplate = importAction == SmartPasteImportAction.SAVE_AS_TEMPLATE ||
        importAction == SmartPasteImportAction.SAVE_TEMPLATE_AND_ADD
    val isInboxAction = importAction == SmartPasteImportAction.SAVE_TO_INBOX
    val exceedsTaskLimit = needsTasks && remainingSlots != null && selectedCount > remainingSlots
    val exceedsTopThreeLimit = needsTasks && bulkIsTopThree && selectedCount > remainingTopThreeSlots
    val canSubmit = !isSubmitting &&
        selectedCount > 0 &&
        !exceedsTaskLimit &&
        !exceedsTopThreeLimit &&
        (!needsTemplate || templateName.trim().isNotEmpty())

    fun saveDraftNow() {
        if (clearedOrSubmitted) return
        if (rawText.isNotBlank() || candidates.isNotEmpty()) {
            onDraftChanged(
                SmartPasteDraft(
                    rawText = rawText,
                    separatorMode = separatorMode,
                    customSeparator = customSeparator,
                    duplicateMode = duplicateMode,
                    completedMode = completedMode,
                    importAction = importAction,
                    templateName = templateName,
                    templateDescription = templateDescription,
                    bulkCategory = bulkCategory,
                    bulkSchedule = bulkSchedule,
                    bulkDateIso = bulkDateIso,
                    bulkTimeMinutes = bulkTimeMinutes,
                    bulkReminderMode = bulkReminderMode,
                    bulkIsTopThree = bulkIsTopThree,
                    candidates = candidates,
                    isInPreview = step == SmartPasteStep.PREVIEW
                )
            )
        } else {
            onDraftChanged(null)
        }
    }

    val latestSaveDraftNow by rememberUpdatedState(::saveDraftNow)
    DisposableEffect(Unit) {
        onDispose {
            latestSaveDraftNow()
        }
    }

    fun dismissPreservingDraft() {
        previewJob?.cancel()
        parseGeneration.incrementAndGet()
        saveDraftNow()
        onDismiss()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.border,
        focusedTextColor = tokens.inkPrimary,
        unfocusedTextColor = tokens.inkPrimary,
        focusedLabelColor = tokens.accent,
        unfocusedLabelColor = tokens.inkSecondary,
        cursorColor = tokens.accent,
        focusedContainerColor = tokens.cardBg,
        unfocusedContainerColor = tokens.cardBg
    )

    ModalBottomSheet(
        onDismissRequest = { dismissPreservingDraft() },
        sheetState = sheetState,
        containerColor = tokens.sheetBg,
        contentColor = tokens.inkPrimary,
        shape = RoundedCornerShape(topStart = tokens.sheetCorner, topEnd = tokens.sheetCorner)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (step == SmartPasteStep.PREVIEW) {
                        IconButton(
                            onClick = { step = SmartPasteStep.INPUT },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.a11y_back_to_text_input),
                                tint = tokens.inkPrimary
                            )
                        }
                    }
                    Column {
                        Text(stringResource(R.string.a11y_smart_paste),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = if (step == SmartPasteStep.INPUT) {
                                "Offline text-to-tasks & template import"
                            } else {
                                "Review, edit, and confirm before importing"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }
                IconButton(
                    onClick = { dismissPreservingDraft() },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(tokens.cardBg)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.a11y_close_smart_paste),
                        tint = tokens.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (step == SmartPasteStep.INPUT) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Explicit Paste & Clear bar (never reads clipboard automatically)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                haptics.buttonPress()
                                val clipText = clipboardManager.getText()?.text.orEmpty()
                                if (clipText.isBlank()) {
                                    errorBanner = "Clipboard is empty or has no text."
                                } else {
                                    val combinedLength = if (rawText.isBlank()) clipText.length else rawText.length + 1 + clipText.length
                                    if (combinedLength > SmartPasteParser.MAX_INPUT_CHARS) {
                                        errorBanner = "Clipboard text ($combinedLength total chars) exceeds the ${SmartPasteParser.MAX_INPUT_CHARS} character limit. Please paste a smaller portion — existing text was left intact."
                                    } else {
                                        errorBanner = null
                                        rawText = if (rawText.isBlank()) clipText else "$rawText\n$clipText"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accent,
                                contentColor = tokens.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ui_paste), style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = {
                                haptics.buttonPress()
                                previewJob?.cancel()
                                parseGeneration.incrementAndGet()
                                isParsing = false
                                clearedOrSubmitted = false
                                rawText = ""
                                candidates = emptyList()
                                errorBanner = null
                                onDraftChanged(null)
                            },
                            enabled = rawText.isNotEmpty() || candidates.isNotEmpty(),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            border = BorderStroke(1.dp, tokens.border),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = null,
                                tint = tokens.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.a11y_clear), color = tokens.inkSecondary)
                        }
                    }

                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { updated ->
                            if (updated.length > SmartPasteParser.MAX_INPUT_CHARS && updated.length > rawText.length) {
                                errorBanner = "Input (${updated.length} chars) exceeds the ${SmartPasteParser.MAX_INPUT_CHARS} character limit. Please split your paste into smaller batches — existing text was left intact."
                            } else {
                                clearedOrSubmitted = false
                                rawText = updated
                                errorBanner = null
                            }
                        },
                        placeholder = {
                            Text(stringResource(R.string.ui_paste_a_checklist_whatsapp_message_comma_separated_tasks),
                                color = tokens.inkMuted
                            )
                        },
                        minLines = 6,
                        maxLines = 12,
                        shape = RoundedCornerShape(tokens.cardCorner),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    (errorBanner ?: liveParse.limitExceededMessage)?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.warning
                        )
                    }

                    // Live automatic format detection + live count
                    Surface(
                        shape = RoundedCornerShape(tokens.cardCorner),
                        color = tokens.cardBg,
                        border = BorderStroke(1.dp, tokens.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.ui_detected_format),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkMuted
                                )
                                Text(
                                    text = if (isParsing) stringResource(R.string.smart_paste_analyzing) else stringResource(liveParse.detectedFormat.labelRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.inkPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = if (liveParse.items.isNotEmpty()) tokens.accentSoft else tokens.cardElevated,
                                border = BorderStroke(1.dp, tokens.borderSubtle)
                            ) {
                                Text(
                                    text = if (isParsing) {
                                        "Parsing..."
                                    } else if (liveParse.limitExceededMessage != null) {
                                        "Limit exceeded"
                                    } else {
                                        "${liveParse.items.size} task${if (liveParse.items.size == 1) "" else "s"} detected"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (liveParse.limitExceededMessage != null) {
                                        tokens.warning
                                    } else if (liveParse.items.isNotEmpty()) {
                                        tokens.accent
                                    } else {
                                        tokens.inkSecondary
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(stringResource(R.string.ui_separator),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmartPasteSeparatorMode.entries.forEach { mode ->
                            SmartPasteChip(
                                label = stringResource(mode.labelRes),
                                selected = separatorMode == mode,
                                tokens = tokens,
                                onClick = {
                                    haptics.segmentSwitch()
                                    separatorMode = mode
                                }
                            )
                        }
                    }

                    if (separatorMode == SmartPasteSeparatorMode.CUSTOM) {
                        OutlinedTextField(
                            value = customSeparator,
                            onValueChange = { customSeparator = it },
                            label = { Text(stringResource(R.string.ui_custom_separator_e_g_or_or)) },
                            singleLine = true,
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                Button(
                    onClick = {
                        haptics.buttonPress()
                        enterPreview()
                    },
                    enabled = !isParsing && liveParse.limitExceededMessage == null && liveParse.items.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = tokens.onAccent
                    )
                ) {
                    Text(
                        text = if (isParsing) "Analyzing..." else "Preview Tasks (${liveParse.items.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else {
                // STEP 2 — Interactive Preview + Options
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    // Selection summary + bulk actions bar
                    item(key = "header_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Selected: $selectedCount of ${visibleItems.size}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.inkPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(
                                        onClick = {
                                            val nextSelected = !allVisibleSelected
                                            candidates = candidates.map { item ->
                                                if (item.isSkipped) item else item.copy(isSelected = nextSelected)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (allVisibleSelected) "Deselect All" else "Select All",
                                            color = tokens.accent
                                        )
                                    }
                                    if (skippedItems.isNotEmpty()) {
                                        TextButton(
                                            onClick = { showSkippedDialog = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Restore,
                                                contentDescription = null,
                                                tint = tokens.warning,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Restore (${skippedItems.size})",
                                                color = tokens.warning
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedCount >= 2) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        val selectedIds = selectedVisibleItems.map { it.id }.toSet()
                                        val mergedTitle = selectedVisibleItems.joinToString(", ") { it.title.trim() }
                                        var insertedMerged = false
                                        val updated = mutableListOf<SmartPasteCandidate>()
                                        for (item in candidates) {
                                            if (!item.isSkipped && item.id in selectedIds) {
                                                if (!insertedMerged) {
                                                    updated.add(
                                                        item.copy(
                                                            title = mergedTitle,
                                                            isSelected = true
                                                        )
                                                    )
                                                    insertedMerged = true
                                                }
                                            } else {
                                                updated.add(item)
                                            }
                                        }
                                        candidates = SmartPasteParser.recomputeDuplicateFlags(
                                            updated,
                                            scheduledOnTargetDate
                                        )
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(1.dp, tokens.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MergeType,
                                        contentDescription = null,
                                        tint = tokens.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Merge $selectedCount Selected",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.inkPrimary
                                    )
                                }
                            }

                            // Duplicate detection strip (Phase 7)
                            if (hasAnyDuplicates) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.cardCorner),
                                    color = tokens.cardBg,
                                    border = BorderStroke(1.dp, tokens.warning.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(stringResource(R.string.ui_duplicate_detection),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.warning
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            DuplicateHandlingMode.entries.forEach { mode ->
                                                SmartPasteChip(
                                                    label = stringResource(mode.labelRes),
                                                    selected = duplicateMode == mode,
                                                    tokens = tokens,
                                                    onClick = {
                                                        duplicateMode = mode
                                                        candidates = applyPoliciesToList(candidates, mode, completedMode)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Completed checkbox handling strip (Phase 7)
                            if (hasCompletedItems) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.cardCorner),
                                    color = tokens.cardBg,
                                    border = BorderStroke(1.dp, tokens.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(stringResource(R.string.ui_completed_checkboxes_in_source_never_auto_completed),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.inkMuted
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CompletedHandlingMode.entries.forEach { mode ->
                                                SmartPasteChip(
                                                    label = stringResource(mode.labelRes),
                                                    selected = completedMode == mode,
                                                    tokens = tokens,
                                                    onClick = {
                                                        completedMode = mode
                                                        candidates = applyPoliciesToList(candidates, duplicateMode, mode)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (visibleItems.isEmpty()) {
                        item(key = "empty_preview") {
                            Surface(
                                shape = RoundedCornerShape(tokens.cardCorner),
                                color = tokens.cardBg,
                                border = BorderStroke(1.dp, tokens.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(stringResource(R.string.ui_no_active_items_in_preview),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.inkPrimary
                                    )
                                    if (skippedItems.isNotEmpty()) {
                                        TextButton(
                                            onClick = {
                                                candidates = candidates.map {
                                                    it.copy(isSkipped = false, isSelected = true, skipReason = null)
                                                }
                                            }
                                        ) {
                                            Text("Restore all ${skippedItems.size} skipped items", color = tokens.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Individual task rows
                    itemsIndexed(visibleItems, key = { _, item -> item.id }) { idx, item ->
                        val isEditing = editingItemId == item.id
                        Surface(
                            shape = RoundedCornerShape(tokens.cardCorner),
                            color = tokens.cardBg,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    item.duplicateInPaste || item.duplicateOnTargetDate -> tokens.warning.copy(alpha = 0.55f)
                                    item.isSelected -> tokens.accent.copy(alpha = 0.45f)
                                    else -> tokens.borderSubtle
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                if (isEditing) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = editingDraft,
                                            onValueChange = { editingDraft = it },
                                            singleLine = true,
                                            colors = fieldColors,
                                            shape = RoundedCornerShape(ExecutingRadii.sm),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val updatedTitle = editingDraft.trim()
                                                if (updatedTitle.isNotEmpty()) {
                                                    candidates = SmartPasteParser.recomputeDuplicateFlags(
                                                        candidates.map {
                                                            if (it.id == item.id) it.copy(title = updatedTitle) else it
                                                        },
                                                        scheduledOnTargetDate
                                                    )
                                                }
                                                editingItemId = null
                                            }
                                        ) {
                                            Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_save_edit), tint = tokens.success)
                                        }
                                        IconButton(onClick = { editingItemId = null }) {
                                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_cancel_edit), tint = tokens.inkMuted)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = item.isSelected,
                                            onCheckedChange = { checked ->
                                                candidates = candidates.map {
                                                    if (it.id == item.id) it.copy(isSelected = checked) else it
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = tokens.accent,
                                                checkmarkColor = tokens.onAccent,
                                                uncheckedColor = tokens.inkMuted
                                            )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    editingItemId = item.id
                                                    editingDraft = item.title
                                                }
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.inkPrimary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.duplicateInPaste || item.duplicateOnTargetDate || item.wasCompletedInSource) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (item.duplicateOnTargetDate) {
                                                        MiniBadge("Already on date", tokens.warning)
                                                    } else if (item.duplicateInPaste) {
                                                        MiniBadge("Duplicate in paste", tokens.warning)
                                                    }
                                                    if (item.wasCompletedInSource) {
                                                        MiniBadge("Checked in source · imports pending", tokens.inkMuted)
                                                    }
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                editingItemId = item.id
                                                editingDraft = item.title
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = stringResource(R.string.a11y_edit_title),
                                                tint = tokens.inkSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val autoSplit = SmartPasteParser.splitIndividualTask(item.title)
                                                if (autoSplit.size > 1) {
                                                    val newItems = autoSplit.mapIndexed { splitIdx, piece ->
                                                        SmartPasteCandidate(
                                                            id = nextIdSeed + splitIdx,
                                                            title = piece,
                                                            wasCompletedInSource = item.wasCompletedInSource,
                                                            isSelected = item.isSelected,
                                                            sourceOrder = item.sourceOrder
                                                        )
                                                    }
                                                    nextIdSeed += autoSplit.size + 2L
                                                    val idxAll = candidates.indexOfFirst { it.id == item.id }
                                                    if (idxAll >= 0) {
                                                        val mutable = candidates.toMutableList()
                                                        mutable.removeAt(idxAll)
                                                        mutable.addAll(idxAll, newItems)
                                                        candidates = SmartPasteParser.recomputeDuplicateFlags(
                                                            mutable,
                                                            scheduledOnTargetDate
                                                        )
                                                    }
                                                } else {
                                                    customSplitDelimiter = ""
                                                    splitDialogItem = item
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.CallSplit,
                                                contentDescription = stringResource(R.string.a11y_split_task),
                                                tint = tokens.inkSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx > 0) {
                                                    val prevId = visibleItems[idx - 1].id
                                                    val i1 = candidates.indexOfFirst { it.id == item.id }
                                                    val i2 = candidates.indexOfFirst { it.id == prevId }
                                                    if (i1 >= 0 && i2 >= 0) {
                                                        val mutable = candidates.toMutableList()
                                                        val moved = mutable.removeAt(i1)
                                                        mutable.add(i2, moved)
                                                        candidates = mutable
                                                    }
                                                }
                                            },
                                            enabled = idx > 0,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowUpward,
                                                contentDescription = stringResource(R.string.a11y_move_up),
                                                tint = if (idx > 0) tokens.inkSecondary else tokens.inkMuted.copy(alpha = 0.35f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx < visibleItems.lastIndex) {
                                                    val nextId = visibleItems[idx + 1].id
                                                    val i1 = candidates.indexOfFirst { it.id == item.id }
                                                    val i2 = candidates.indexOfFirst { it.id == nextId }
                                                    if (i1 >= 0 && i2 >= 0) {
                                                        val mutable = candidates.toMutableList()
                                                        val moved = mutable.removeAt(i1)
                                                        mutable.add(i2, moved)
                                                        candidates = mutable
                                                    }
                                                }
                                            },
                                            enabled = idx < visibleItems.lastIndex,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowDownward,
                                                contentDescription = stringResource(R.string.a11y_move_down),
                                                tint = if (idx < visibleItems.lastIndex) tokens.inkSecondary else tokens.inkMuted.copy(alpha = 0.35f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                candidates = SmartPasteParser.recomputeDuplicateFlags(
                                                    candidates.map {
                                                        if (it.id == item.id) {
                                                            it.copy(isSelected = false, isSkipped = true, skipReason = "Removed")
                                                        } else {
                                                            it
                                                        }
                                                    },
                                                    scheduledOnTargetDate
                                                )
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.a11y_remove_task),
                                                tint = tokens.danger,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Phase 5 — Collapsible Bulk Settings (collapsed by default)
                    item(key = "bulk_settings") {
                        Surface(
                            shape = RoundedCornerShape(tokens.cardCorner),
                            color = tokens.cardBg,
                            border = BorderStroke(1.dp, tokens.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { bulkExpanded = !bulkExpanded }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.ui_bulk_settings_optional),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = tokens.inkPrimary
                                        )
                                        Text(
                                            text = "$bulkCategory · ${
                                                BulkSchedules.firstOrNull { it.first == bulkSchedule }?.second ?: "One-time"
                                            } · ${formatFriendlyDate(targetDate, today)}${
                                                bulkTimeMinutes?.let { " · ${formatTime12Hour(it)}" } ?: ""
                                            }",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.inkSecondary
                                        )
                                    }
                                    Icon(
                                        imageVector = if (bulkExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = stringResource(R.string.a11y_toggle_bulk_settings),
                                        tint = tokens.inkSecondary
                                    )
                                }

                                AnimatedVisibility(visible = bulkExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(stringResource(R.string.ui_category), style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            BulkCategories.forEach { cat ->
                                                SmartPasteChip(
                                                    label = cat,
                                                    selected = bulkCategory == cat,
                                                    tokens = tokens,
                                                    onClick = { bulkCategory = cat }
                                                )
                                            }
                                        }

                                        Text(stringResource(R.string.ui_schedule), style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            BulkSchedules.forEach { (sched, label) ->
                                                SmartPasteChip(
                                                    label = label,
                                                    selected = bulkSchedule == sched,
                                                    tokens = tokens,
                                                    onClick = { bulkSchedule = sched }
                                                )
                                            }
                                        }

                                        Text(stringResource(R.string.ui_date), style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SmartPasteChip(
                                                label = "Today",
                                                selected = targetDate == today,
                                                tokens = tokens,
                                                onClick = { bulkDateIso = today.toString() }
                                            )
                                            SmartPasteChip(
                                                label = "Tomorrow",
                                                selected = targetDate == today.plusDays(1),
                                                tokens = tokens,
                                                onClick = { bulkDateIso = today.plusDays(1).toString() }
                                            )
                                            SmartPasteChip(
                                                label = "+1 Day",
                                                selected = false,
                                                tokens = tokens,
                                                onClick = { bulkDateIso = targetDate.plusDays(1).toString() }
                                            )
                                            if (targetDate != today && targetDate != today.plusDays(1)) {
                                                SmartPasteChip(
                                                    label = formatFriendlyDate(targetDate, today),
                                                    selected = true,
                                                    tokens = tokens,
                                                    onClick = {}
                                                )
                                            }
                                        }

                                        Text(stringResource(R.string.ui_priority), style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SmartPasteChip(
                                                label = "Normal",
                                                selected = !bulkIsTopThree,
                                                tokens = tokens,
                                                onClick = { bulkIsTopThree = false }
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                                color = if (bulkIsTopThree) tokens.accentSoft else tokens.cardElevated,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (bulkIsTopThree) tokens.accent else tokens.border
                                                ),
                                                modifier = Modifier.clickable { bulkIsTopThree = true }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (bulkIsTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                        contentDescription = null,
                                                        tint = if (bulkIsTopThree) tokens.accent else tokens.inkSecondary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(stringResource(R.string.ui_top_3_high),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (bulkIsTopThree) tokens.inkPrimary else tokens.inkSecondary
                                                    )
                                                }
                                            }
                                        }

                                        Text(stringResource(R.string.ui_time_reminder), style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                                color = if (bulkTimeMinutes != null) tokens.accentSoft else tokens.cardElevated,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (bulkTimeMinutes != null) tokens.accent else tokens.border
                                                ),
                                                modifier = Modifier.clickable { showTimePicker = true }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Schedule,
                                                        contentDescription = null,
                                                        tint = if (bulkTimeMinutes != null) tokens.accent else tokens.inkSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = bulkTimeMinutes?.let { formatTime12Hour(it) } ?: "None",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = tokens.inkPrimary
                                                    )
                                                }
                                            }
                                            if (bulkTimeMinutes != null) {
                                                TextButton(
                                                    onClick = {
                                                        bulkTimeMinutes = null
                                                        bulkReminderMode = ReminderMode.NONE
                                                    }
                                                ) {
                                                    Text(stringResource(R.string.a11y_clear), color = tokens.inkSecondary)
                                                }
                                            }
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                Triple(ReminderMode.NONE, "Disabled", Icons.Outlined.NotificationsOff),
                                                Triple(ReminderMode.NOTIFICATION, "Notification", Icons.Outlined.Notifications),
                                                Triple(ReminderMode.ALARM, "Alarm", Icons.Outlined.Alarm)
                                            ).forEach { (mode, label, icon) ->
                                                val selected = bulkReminderMode == mode
                                                Surface(
                                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                                    color = if (selected) tokens.accentSoft else tokens.cardElevated,
                                                    border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.border),
                                                    modifier = Modifier.clickable {
                                                        bulkReminderMode = mode
                                                        if (mode != ReminderMode.NONE && bulkTimeMinutes == null) {
                                                            bulkTimeMinutes = 9 * 60
                                                        }
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = icon,
                                                            contentDescription = null,
                                                            tint = if (selected) tokens.accent else tokens.inkSecondary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (selected) tokens.inkPrimary else tokens.inkSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Phase 6 — Three Import Actions
                    item(key = "import_action_selector") {
                        Surface(
                            shape = RoundedCornerShape(tokens.cardCorner),
                            color = tokens.cardBg,
                            border = BorderStroke(1.dp, tokens.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(stringResource(R.string.ui_import_action),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkMuted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SmartPasteImportAction.entries.filter {
                                        it != SmartPasteImportAction.SAVE_TO_INBOX || onSaveToInbox != null
                                    }.forEach { action ->
                                        SmartPasteChip(
                                            label = action.label,
                                            selected = importAction == action,
                                            tokens = tokens,
                                            onClick = { importAction = action }
                                        )
                                    }
                                }

                                if (needsTemplate) {
                                    OutlinedTextField(
                                        value = templateName,
                                        onValueChange = { templateName = it },
                                        label = { Text(stringResource(R.string.ui_template_name)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(ExecutingRadii.sm),
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = templateDescription,
                                        onValueChange = { templateDescription = it },
                                        label = { Text(stringResource(R.string.ui_description_optional)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(ExecutingRadii.sm),
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                if (exceedsTaskLimit && remainingSlots != null && maxActiveTasksLimit != null) {
                    Text(
                        text = "Free tier active task limit: $remainingSlots of $maxActiveTasksLimit slots remaining. Deselect ${selectedCount - remainingSlots} item(s) or save as a template. Your pasted draft stays preserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.danger,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                if (exceedsTopThreeLimit) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Top 3 limit: $remainingTopThreeSlots of 3 slots open on ${formatFriendlyDate(targetDate)} ($existingTopThreeOnDate already pinned). Deselect items or switch Priority to Normal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.danger,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { bulkIsTopThree = false }) {
                            Text(stringResource(R.string.ui_use_normal), color = tokens.accent)
                        }
                    }
                }

                errorBanner?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.danger,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                val ctaLabel = when (importAction) {
                    SmartPasteImportAction.ADD_AS_TASKS ->
                        if (selectedCount == 1) "Add 1 Task" else "Add $selectedCount Tasks"
                    SmartPasteImportAction.SAVE_TO_INBOX ->
                        if (selectedCount == 1) "Save 1 to Inbox" else "Save $selectedCount to Inbox"
                    SmartPasteImportAction.SAVE_AS_TEMPLATE ->
                        if (selectedCount == 1) "Save Template (1 Task)" else "Save Template ($selectedCount Tasks)"
                    SmartPasteImportAction.SAVE_TEMPLATE_AND_ADD ->
                        if (selectedCount == 1) "Save Template & Add 1 Task" else "Save Template & Add $selectedCount Tasks"
                }

                Button(
                    onClick = {
                        haptics.buttonPress()
                        isSubmitting = true
                        errorBanner = null
                        if (isInboxAction && onSaveToInbox != null) {
                            onSaveToInbox(selectedVisibleItems.map { it.title }) { ok, err ->
                                isSubmitting = false
                                if (ok) {
                                    clearedOrSubmitted = true
                                    previewJob?.cancel()
                                    parseGeneration.incrementAndGet()
                                    onDraftChanged(null)
                                    onDismiss()
                                } else {
                                    errorBanner = err ?: "Unable to save to Inbox"
                                }
                            }
                            return@Button
                        }
                        val bulk = SmartPasteBulkSettings(
                            category = bulkCategory,
                            scheduleType = bulkSchedule,
                            dateIso = bulkDateIso,
                            startTimeMinutes = bulkTimeMinutes,
                            durationMinutes = 30,
                            reminderMode = bulkReminderMode,
                            reminderTimeMinutes = if (bulkReminderMode != ReminderMode.NONE) bulkTimeMinutes else null,
                            isTopThree = bulkIsTopThree
                        )
                        onSubmit(
                            selectedVisibleItems.map { it.title },
                            bulk,
                            needsTemplate,
                            needsTasks,
                            templateName,
                            templateDescription
                        ) { ok, err ->
                            isSubmitting = false
                            if (ok) {
                                clearedOrSubmitted = true
                                previewJob?.cancel()
                                parseGeneration.incrementAndGet()
                                onDraftChanged(null)
                                onDismiss()
                            } else {
                                errorBanner = err ?: "Unable to complete import"
                            }
                        }
                    },
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = tokens.onAccent
                    )
                ) {
                    Text(
                        text = if (isSubmitting) "Importing..." else ctaLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = bulkTimeMinutes ?: (9 * 60),
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                bulkTimeMinutes = hour * 60 + minute
                showTimePicker = false
            }
        )
    }

    splitDialogItem?.let { item ->
        AlertDialog(
            onDismissRequest = { splitDialogItem = null },
            containerColor = tokens.sheetBg,
            shape = RoundedCornerShape(tokens.cardCorner),
            title = { Text(stringResource(R.string.ui_split_task), color = tokens.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a separator inside \"${item.title}\" (or leave blank to split words in half):",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    OutlinedTextField(
                        value = customSplitDelimiter,
                        onValueChange = { customSplitDelimiter = it },
                        label = { Text(stringResource(R.string.ui_separator_e_g_or_or)) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parts = if (customSplitDelimiter.isNotEmpty()) {
                            item.title.split(customSplitDelimiter).map { it.trim() }.filter { it.isNotEmpty() }
                        } else {
                            val words = item.title.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                            if (words.size >= 2) {
                                val mid = words.size / 2
                                listOf(
                                    words.subList(0, mid).joinToString(" "),
                                    words.subList(mid, words.size).joinToString(" ")
                                )
                            } else {
                                listOf(item.title)
                            }
                        }
                        if (parts.size > 1) {
                            val newItems = parts.mapIndexed { sIdx, part ->
                                SmartPasteCandidate(
                                    id = nextIdSeed + sIdx,
                                    title = part,
                                    wasCompletedInSource = item.wasCompletedInSource,
                                    isSelected = item.isSelected,
                                    sourceOrder = item.sourceOrder
                                )
                            }
                            nextIdSeed += parts.size + 2L
                            val idxAll = candidates.indexOfFirst { it.id == item.id }
                            if (idxAll >= 0) {
                                val mutable = candidates.toMutableList()
                                mutable.removeAt(idxAll)
                                mutable.addAll(idxAll, newItems)
                                candidates = SmartPasteParser.recomputeDuplicateFlags(
                                    mutable,
                                    scheduledOnTargetDate
                                )
                            }
                        }
                        splitDialogItem = null
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                ) { Text(stringResource(R.string.ui_split)) }
            },
            dismissButton = {
                TextButton(onClick = { splitDialogItem = null }) {
                    Text(stringResource(R.string.a11y_cancel), color = tokens.inkSecondary)
                }
            }
        )
    }

    if (showSkippedDialog) {
        AlertDialog(
            onDismissRequest = { showSkippedDialog = false },
            containerColor = tokens.sheetBg,
            shape = RoundedCornerShape(tokens.cardCorner),
            title = { Text("Skipped Items (${skippedItems.size})", color = tokens.inkPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    skippedItems.forEach { skipped ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.cardBg)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skipped.title, style = MaterialTheme.typography.bodyMedium, color = tokens.inkPrimary)
                                skipped.skipReason?.let { reason ->
                                    Text(reason, style = MaterialTheme.typography.labelSmall, color = tokens.warning)
                                }
                            }
                            TextButton(
                                onClick = {
                                    candidates = SmartPasteParser.recomputeDuplicateFlags(
                                        candidates.map {
                                            if (it.id == skipped.id) {
                                                it.copy(isSkipped = false, isSelected = true, skipReason = null)
                                            } else {
                                                it
                                            }
                                        },
                                        scheduledOnTargetDate
                                    )
                                }
                            ) {
                                Text(stringResource(R.string.ui_restore), color = tokens.accent)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        candidates = SmartPasteParser.recomputeDuplicateFlags(
                            candidates.map {
                                if (it.isSkipped) it.copy(isSkipped = false, isSelected = true, skipReason = null) else it
                            },
                            scheduledOnTargetDate
                        )
                        showSkippedDialog = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                ) { Text(stringResource(R.string.ui_restore_all)) }
            },
            dismissButton = {
                TextButton(onClick = { showSkippedDialog = false }) {
                    Text(stringResource(R.string.a11y_done), color = tokens.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun SmartPasteChip(
    label: String,
    selected: Boolean,
    tokens: SmartPasteVisualTokens,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = if (selected) tokens.accentSoft else tokens.cardElevated,
        border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) tokens.inkPrimary else tokens.inkSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun MiniBadge(
    label: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(ExecutingRadii.pill))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

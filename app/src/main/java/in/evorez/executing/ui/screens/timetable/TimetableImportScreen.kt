package `in`.evorez.executing.ui.screens.timetable

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.domain.engine.ParsedTimetableSlot
import `in`.evorez.executing.domain.engine.TimetableParsingEngine
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.TimetableSlotConfidence
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.TimetableInputSource
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.timetable.DecodedImageOutcome
import `in`.evorez.executing.platform.timetable.OcrLanguageMode
import `in`.evorez.executing.platform.timetable.OcrRecognitionResult
import `in`.evorez.executing.platform.timetable.TesseractTimetableOcrProvider
import `in`.evorez.executing.platform.timetable.TimetableCropSpec
import `in`.evorez.executing.platform.timetable.TimetableImageProcessor
import `in`.evorez.executing.platform.timetable.TimetableOcrProvider
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private enum class TimetableImportStep {
    SOURCE,
    REVIEW
}

data class TimetableReviewCandidate(
    val key: String,
    val slot: ParsedTimetableSlot,
    val isSelected: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderOffsetMinutes: Int = 10
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TimetableImportScreen(
    existingEntries: List<TimetableEntryEntity>,
    existingBlocks: List<PlannerBlockEntity>,
    todayIso: String,
    existingBatches: List<TimetableBatchEntity> = emptyList(),
    ocrProvider: TimetableOcrProvider? = null,
    onBack: () -> Unit,
    onImportBatch: (
        batchName: String,
        sourceType: TimetableInputSource,
        entries: List<TimetableEntryEntity>,
        effectiveFromDateIso: String,
        effectiveUntilDateIso: String?
    ) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val resolvedOcrProvider = remember(context, ocrProvider) {
        ocrProvider ?: TesseractTimetableOcrProvider(context.applicationContext)
    }
    val scope = rememberCoroutineScope()
    val bottomClearance = LocalExecutingBottomClearance.current

    var step by remember { mutableStateOf(TimetableImportStep.SOURCE) }
    var batchName by remember { mutableStateOf("Semester Timetable") }
    var sourceType by remember { mutableStateOf(TimetableInputSource.TEXT_PASTE) }
    var rawText by remember { mutableStateOf("") }
    var effectiveFromIso by remember(todayIso) { mutableStateOf(todayIso) }
    var effectiveUntilIso by remember { mutableStateOf<String?>(null) }
    var showFromDatePicker by remember { mutableStateOf(false) }
    var showUntilDatePicker by remember { mutableStateOf(false) }

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropSpec by remember { mutableStateOf(TimetableCropSpec()) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var ocrLanguageMode by remember { mutableStateOf(OcrLanguageMode.ENGLISH) }
    var isScanningOcr by remember { mutableStateOf(false) }
    var activeOcrJob by remember { mutableStateOf<Job?>(null) }
    var ocrBanner by remember { mutableStateOf<String?>(null) }
    var errorBanner by remember { mutableStateOf<String?>(null) }

    var candidates by remember { mutableStateOf<List<TimetableReviewCandidate>>(emptyList()) }
    var excludedSlots by remember { mutableStateOf<List<ParsedTimetableSlot>>(emptyList()) }
    var showSkippedRows by remember { mutableStateOf(false) }
    var nextCandidateId by remember { mutableIntStateOf(1) }

    var timePickerTarget by remember { mutableStateOf<Pair<Int, Boolean>?>(null) } // index, isStart

    DisposableEffect(Unit) {
        onDispose {
            activeOcrJob?.cancel()
            TimetableImageProcessor.clearTempCache(context)
        }
    }

    val croppedPreviewBitmap = remember(sourceBitmap, cropSpec) {
        sourceBitmap?.let { bmp ->
            runCatching { TimetableImageProcessor.applyCropAndRotation(bmp, cropSpec) }.getOrNull()
        }
    }

    fun runOcrScan(targetBitmap: Bitmap, mode: OcrLanguageMode) {
        activeOcrJob?.cancel()
        isScanningOcr = true
        errorBanner = null
        activeOcrJob = scope.launch {
            try {
                val ocr = withContext(Dispatchers.Default) {
                    resolvedOcrProvider.recognize(targetBitmap, mode)
                }
                when (ocr) {
                    is OcrRecognitionResult.Success -> {
                        val spatialParsed = TimetableParsingEngine.parseSpatialBlocks(ocr.blocks)
                        val parsed = if (spatialParsed.slots.isEmpty() && ocr.rawText.isNotBlank()) {
                            TimetableParsingEngine.parseTimetableText(ocr.rawText)
                        } else {
                            spatialParsed
                        }
                        candidates = parsed.slots.map { slot ->
                            TimetableReviewCandidate(
                                key = "ocr_${nextCandidateId++}",
                                slot = slot
                            )
                        }
                        excludedSlots = parsed.excludedSlots
                        if (ocr.rawText.isNotBlank()) rawText = ocr.rawText
                        ocrBanner = if (parsed.slots.isNotEmpty()) {
                            "Offline OCR (${mode.displayLabel}) recognized ${ocr.blocks.size} lines and extracted ${parsed.slots.size} classes. Review & edit before saving."
                        } else {
                            "Offline OCR (${mode.displayLabel}) read ${ocr.blocks.size} text lines, but no schedule slots matched automatically. Edit the text below or tap Review Classes to add manually."
                        }
                    }
                    is OcrRecognitionResult.Unavailable -> {
                        ocrBanner = ocr.message
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                isScanningOcr = false
            }
        }
    }

    fun handleImageUri(uri: Uri?, pickedSource: TimetableInputSource, tempFileToClean: File? = null) {
        if (uri == null) return
        sourceType = pickedSource
        errorBanner = null
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                try {
                    TimetableImageProcessor.decodeBoundedBitmap(context, uri)
                } finally {
                    TimetableImageProcessor.deleteTempFile(tempFileToClean)
                }
            }
            when (outcome) {
                is DecodedImageOutcome.Failure -> {
                    errorBanner = outcome.reason
                }
                is DecodedImageOutcome.Success -> {
                    sourceBitmap = outcome.bitmap
                    cropSpec = TimetableCropSpec()
                    runOcrScan(outcome.bitmap, ocrLanguageMode)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        handleImageUri(uri, TimetableInputSource.IMAGE_GALLERY)
    }

    val legacyImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        handleImageUri(uri, TimetableInputSource.IMAGE_GALLERY)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { saved ->
        AppLockManager.clearSuppressRelock()
        val file = pendingCameraFile
        pendingCameraFile = null
        if (saved && file != null && file.exists()) {
            val uri = Uri.fromFile(file)
            handleImageUri(uri, TimetableInputSource.IMAGE_CAMERA, tempFileToClean = file)
        } else {
            TimetableImageProcessor.deleteTempFile(file)
        }
    }

    val candidateEntries = remember(candidates, effectiveFromIso, effectiveUntilIso) {
        candidates.filter { it.isSelected }.mapNotNull { cand ->
            cand.slot.toEntryOrNull(
                batchId = 0L,
                effectiveFromDateIso = effectiveFromIso,
                effectiveUntilDateIso = effectiveUntilIso
            )?.copy(
                reminderEnabled = cand.reminderEnabled,
                reminderOffsetMinutes = cand.reminderOffsetMinutes
            )
        }
    }

    val conflicts = remember(candidateEntries, existingEntries, existingBatches, existingBlocks, todayIso) {
        val parsedToday = runCatching { LocalDate.parse(todayIso) }.getOrDefault(LocalDate.now())
        TimetableScheduleResolver.detectConflicts(
            candidates = candidateEntries,
            existingEntries = existingEntries,
            existingBatches = existingBatches,
            existingBlocks = existingBlocks,
            today = parsedToday
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = if (step == TimetableImportStep.SOURCE) "Import Timetable" else "Review Classes",
            onBack = {
                if (step == TimetableImportStep.REVIEW) {
                    step = TimetableImportStep.SOURCE
                } else {
                    onBack()
                }
            },
            actions = {
                if (step == TimetableImportStep.REVIEW) {
                    TextButton(
                        onClick = {
                            val newId = nextCandidateId++
                            candidates = candidates + TimetableReviewCandidate(
                                key = "manual_$newId",
                                slot = ParsedTimetableSlot(
                                    id = newId.toLong(),
                                    dayOfWeek = DayOfWeek.MONDAY.value,
                                    subject = "New Class",
                                    startMinutes = 9 * 60,
                                    endMinutes = 10 * 60,
                                    confidence = TimetableSlotConfidence.HIGH
                                ),
                                isSelected = true
                            )
                        }
                    ) {
                        Text("+ Add", color = colors.accent)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomClearance + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step == TimetableImportStep.SOURCE) {
                item {
                    ExecutingCard(elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "1. Load Image or Paste Schedule",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Timetable classes appear on your Schedule & Calendar without altering Discipline Score, Streaks, Ranks, or Top 3 priorities.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        AppLockManager.suppressNextRelockForSystemActivity()
                                        runCatching {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }.onFailure {
                                            legacyImageLauncher.launch("image/*")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(ExecutingBorders.standard, colors.border)
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.accent)
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Pick Image", color = colors.textPrimary)
                                }

                                OutlinedButton(
                                    onClick = {
                                        AppLockManager.suppressNextRelockForSystemActivity()
                                        runCatching {
                                            val (uri, file) = TimetableImageProcessor.createCameraCaptureUri(context)
                                            pendingCameraFile = file
                                            cameraLauncher.launch(uri)
                                        }.onFailure {
                                            AppLockManager.clearSuppressRelock()
                                            errorBanner = "No camera app available on this device."
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(ExecutingBorders.standard, colors.border)
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.accent)
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Take Photo", color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }

                if (croppedPreviewBitmap != null) {
                    item {
                        ExecutingCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Reference Image & Crop",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                cropSpec = cropSpec.copy(rotationDegrees = (cropSpec.rotationDegrees + 90) % 360)
                                            }
                                        ) {
                                            Icon(Icons.Outlined.RotateRight, contentDescription = "Rotate 90 degrees", tint = colors.accent)
                                        }
                                        TextButton(
                                            onClick = {
                                                sourceBitmap = null
                                                ocrBanner = null
                                            }
                                        ) {
                                            Text("Clear", color = colors.textSecondary)
                                        }
                                    }
                                }

                                Image(
                                    bitmap = croppedPreviewBitmap.asImageBitmap(),
                                    contentDescription = "Timetable reference image",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .clip(RoundedCornerShape(ExecutingRadii.md))
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val presets = listOf(
                                        "Full" to TimetableCropSpec(0f, 0f, 1f, 1f, cropSpec.rotationDegrees),
                                        "Top Half" to TimetableCropSpec(0f, 0f, 1f, 0.55f, cropSpec.rotationDegrees),
                                        "Bottom Half" to TimetableCropSpec(0f, 0.45f, 1f, 1f, cropSpec.rotationDegrees),
                                        "Center Grid" to TimetableCropSpec(0.05f, 0.12f, 0.95f, 0.88f, cropSpec.rotationDegrees)
                                    )
                                    presets.forEach { (label, preset) ->
                                        Surface(
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            color = colors.surfaceElevated,
                                            border = BorderStroke(ExecutingBorders.standard, colors.border),
                                            modifier = Modifier.clickable { cropSpec = preset }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OcrLanguageMode.entries.forEach { mode ->
                                        val selected = ocrLanguageMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            color = if (selected) colors.accentSoft else colors.surfaceElevated,
                                            border = BorderStroke(
                                                ExecutingBorders.standard,
                                                if (selected) colors.accent else colors.border
                                            ),
                                            modifier = Modifier.clickable(role = Role.RadioButton) {
                                                ocrLanguageMode = mode
                                            }
                                        ) {
                                            Text(
                                                text = mode.displayLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Button(
                                        onClick = {
                                            haptics.buttonPress()
                                            runOcrScan(croppedPreviewBitmap, ocrLanguageMode)
                                        },
                                        enabled = !isScanningOcr,
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accent,
                                            contentColor = colors.onAccent
                                        )
                                    ) {
                                        Text(
                                            text = if (isScanningOcr) "Scanning..." else "Scan Cropped",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ocrBanner?.let { msg ->
                    item {
                        ExecutingCard {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                errorBanner?.let { err ->
                    item {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                    }
                }

                item {
                    ExecutingCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Paste Timetable Text (Optional)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Example: Mon 9:00-10:00 Data Structures (Room 204)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            OutlinedTextField(
                                value = rawText,
                                onValueChange = { rawText = it },
                                placeholder = { Text("Mon 9:00 AM - 10:00 AM Algorithms Room 302\nTue 11:00-12:30 Physics Lab...") },
                                minLines = 5,
                                maxLines = 10,
                                colors = executingTextFieldColors(),
                                shape = RoundedCornerShape(ExecutingRadii.md),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (candidates.isEmpty()) {
                                            val nid = nextCandidateId++
                                            candidates = listOf(
                                                TimetableReviewCandidate(
                                                    key = "manual_$nid",
                                                    slot = ParsedTimetableSlot(
                                                        id = nid.toLong(),
                                                        dayOfWeek = DayOfWeek.MONDAY.value,
                                                        subject = "Morning Class",
                                                        startMinutes = 9 * 60,
                                                        endMinutes = 10 * 60,
                                                        confidence = TimetableSlotConfidence.HIGH
                                                    )
                                                )
                                            )
                                        }
                                        sourceType = TimetableInputSource.MANUAL
                                        step = TimetableImportStep.REVIEW
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(ExecutingBorders.standard, colors.border)
                                ) {
                                    Text("Enter Manually", color = colors.textPrimary)
                                }

                                Button(
                                    onClick = {
                                        haptics.buttonPress()
                                        if (rawText.isNotBlank()) {
                                            val parsed = TimetableParsingEngine.parseTimetableText(rawText)
                                            candidates = parsed.slots.map { slot ->
                                                TimetableReviewCandidate(
                                                    key = "parsed_${nextCandidateId++}",
                                                    slot = slot
                                                )
                                            }
                                            excludedSlots = parsed.excludedSlots
                                            if (sourceBitmap == null) {
                                                sourceType = TimetableInputSource.TEXT_PASTE
                                            }
                                        }
                                        step = TimetableImportStep.REVIEW
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent
                                    )
                                ) {
                                    Text("Review Classes", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                // VIEW 2: REVIEW & EDIT PARSED CLASSES
                item {
                    ExecutingCard(elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = batchName,
                                onValueChange = { batchName = it.take(80) },
                                label = { Text("Timetable Name (e.g. Fall Semester)") },
                                singleLine = true,
                                colors = executingTextFieldColors(),
                                shape = RoundedCornerShape(ExecutingRadii.sm),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showFromDatePicker = true },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    val d = runCatching { LocalDate.parse(effectiveFromIso) }.getOrNull()
                                    Text("From: ${d?.let(::formatFriendlyDate) ?: effectiveFromIso}", color = colors.textPrimary)
                                }
                                OutlinedButton(
                                    onClick = { showUntilDatePicker = true },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    val untilLabel = effectiveUntilIso?.let { iso ->
                                        runCatching { formatFriendlyDate(LocalDate.parse(iso)) }.getOrDefault(iso)
                                    } ?: "Ongoing"
                                    Text("Until: $untilLabel", color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }

                if (croppedPreviewBitmap != null) {
                    item {
                        ExecutingCard {
                            Image(
                                bitmap = croppedPreviewBitmap.asImageBitmap(),
                                contentDescription = "Cropped timetable reference",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 150.dp)
                                    .clip(RoundedCornerShape(ExecutingRadii.sm))
                            )
                        }
                    }
                }

                if (conflicts.isNotEmpty()) {
                    item {
                        ExecutingCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${conflicts.size} Potential Overlap${if (conflicts.size == 1) "" else "s"} Detected",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.danger
                                )
                                conflicts.take(3).forEach { c ->
                                    Text(
                                        text = "${c.candidateSubject} overlaps with ${c.conflictingTitle} (${c.conflictSource})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                if (excludedSlots.isNotEmpty()) {
                    item {
                        ExecutingCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showSkippedRows = !showSkippedRows },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${excludedSlots.size} Break / Free Slot${if (excludedSlots.size == 1) "" else "s"} Excluded",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textSecondary
                                    )
                                    Text(
                                        text = if (showSkippedRows) "Hide" else "Show & Restore",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                }
                                if (showSkippedRows) {
                                    excludedSlots.forEach { sk ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${sk.rawSourceText.ifBlank { sk.subject }} (${sk.exclusionReason ?: "Excluded"})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = {
                                                    val rid = nextCandidateId++
                                                    candidates = candidates + TimetableReviewCandidate(
                                                        key = "restored_$rid",
                                                        slot = sk.copy(
                                                            id = rid.toLong(),
                                                            dayOfWeek = sk.dayOfWeek ?: DayOfWeek.MONDAY.value,
                                                            startMinutes = sk.startMinutes ?: (12 * 60),
                                                            endMinutes = sk.endMinutes ?: (13 * 60),
                                                            isExcluded = false,
                                                            exclusionReason = null,
                                                            uncertaintyReasons = listOf("Restored from excluded row"),
                                                            confidence = TimetableSlotConfidence.NEEDS_REVIEW
                                                        ),
                                                        isSelected = true
                                                    )
                                                    excludedSlots = excludedSlots - sk
                                                }
                                            ) {
                                                Text("Restore", color = colors.accent)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (candidates.isEmpty()) {
                    item {
                        ExecutingCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No classes parsed yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Tap + Add above to enter your classes manually, or go back and paste schedule lines.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(candidates, key = { _, item -> item.key }) { idx, cand ->
                        TimetableCandidateCard(
                            candidate = cand,
                            onChange = { updated ->
                                candidates = candidates.toMutableList().apply { set(idx, updated) }
                            },
                            onRemove = {
                                candidates = candidates.toMutableList().apply { removeAt(idx) }
                            },
                            onPickStart = { timePickerTarget = idx to true },
                            onPickEnd = { timePickerTarget = idx to false }
                        )
                    }
                }

                item {
                    Button(
                        onClick = {
                            haptics.buttonPress()
                            onImportBatch(
                                batchName,
                                sourceType,
                                candidateEntries,
                                effectiveFromIso,
                                effectiveUntilIso
                            )
                            onBack()
                        },
                        enabled = candidateEntries.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        )
                    ) {
                        Text(
                            text = "Save ${candidateEntries.size} Class${if (candidateEntries.size == 1) "" else "es"} to Schedule",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showFromDatePicker) {
        val initMs = remember(effectiveFromIso) {
            runCatching {
                LocalDate.parse(effectiveFromIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrElse { System.currentTimeMillis() }
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initMs)
        DatePickerDialog(
            onDismissRequest = { showFromDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        effectiveFromIso = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showFromDatePicker = false
                }) { Text("Select", color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showFromDatePicker = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        ) { DatePicker(state = state) }
    }

    if (showUntilDatePicker) {
        val initMs = remember(effectiveUntilIso) {
            val base = effectiveUntilIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now().plusMonths(4)
            base.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initMs)
        DatePickerDialog(
            onDismissRequest = { showUntilDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        effectiveUntilIso = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showUntilDatePicker = false
                }) { Text("Select", color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showUntilDatePicker = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        ) { DatePicker(state = state) }
    }

    timePickerTarget?.let { (idx, isStart) ->
        val cand = candidates.getOrNull(idx)
        if (cand != null) {
            val curStart = cand.slot.startMinutes ?: (9 * 60)
            val curEnd = cand.slot.endMinutes ?: (10 * 60)
            ExecutingTimePickerDialog(
                initialMinutes = if (isStart) curStart else curEnd,
                onDismiss = { timePickerTarget = null },
                onConfirm = { h, m ->
                    val mins = h * 60 + m
                    val updatedSlot = if (isStart) {
                        val safeEnd = maxOf(curEnd, mins + 30).coerceAtMost(1440)
                        cand.slot.copy(
                            startMinutes = mins,
                            endMinutes = safeEnd,
                            isTimeAmbiguous = false,
                            uncertaintyReasons = emptyList(),
                            confidence = TimetableSlotConfidence.HIGH
                        )
                    } else {
                        val safeEnd = mins.coerceAtLeast(curStart + 15).coerceAtMost(1440)
                        cand.slot.copy(
                            startMinutes = curStart,
                            endMinutes = safeEnd,
                            isTimeAmbiguous = false,
                            uncertaintyReasons = emptyList(),
                            confidence = TimetableSlotConfidence.HIGH
                        )
                    }
                    candidates = candidates.toMutableList().apply {
                        set(idx, cand.copy(slot = updatedSlot))
                    }
                    timePickerTarget = null
                }
            )
        }
    }
}

@Composable
private fun TimetableCandidateCard(
    candidate: TimetableReviewCandidate,
    onChange: (TimetableReviewCandidate) -> Unit,
    onRemove: () -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val slot = candidate.slot
    val startMin = slot.startMinutes ?: (9 * 60)
    val endMin = slot.endMinutes ?: (10 * 60)

    ExecutingCard(elevated = slot.needsAttention) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onChange(candidate.copy(isSelected = !candidate.isSelected)) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (candidate.isSelected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (candidate.isSelected) colors.accent else colors.textSecondary
                    )
                }
                OutlinedTextField(
                    value = slot.subject,
                    onValueChange = {
                        onChange(
                            candidate.copy(
                                slot = slot.copy(
                                    subject = it.take(120),
                                    confidence = if (it.isNotBlank() && !slot.isTimeAmbiguous) TimetableSlotConfidence.HIGH else slot.confidence
                                )
                            )
                        )
                    },
                    label = { Text("Subject") },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove class", tint = colors.textSecondary)
                }
            }

            if (slot.needsAttention && slot.uncertaintyReasons.isNotEmpty()) {
                Text(
                    text = "Check details: ${slot.uncertaintyReasons.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.danger
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DayOfWeek.entries.forEach { dow ->
                    val active = slot.dayOfWeek == dow.value
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (active) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(ExecutingBorders.standard, if (active) colors.accent else colors.border),
                        modifier = Modifier.clickable(role = Role.RadioButton) {
                            onChange(candidate.copy(slot = slot.copy(dayOfWeek = dow.value)))
                        }
                    ) {
                        Text(
                            text = dow.name.take(3),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickStart,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accent)
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(formatTime12Hour(startMin), color = colors.textPrimary)
                }
                OutlinedButton(
                    onClick = onPickEnd,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accent)
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(formatTime12Hour(endMin), color = colors.textPrimary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = slot.room,
                    onValueChange = { onChange(candidate.copy(slot = slot.copy(room = it.take(40)))) },
                    label = { Text("Room") },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = slot.instructor,
                    onValueChange = { onChange(candidate.copy(slot = slot.copy(instructor = it.take(60)))) },
                    label = { Text("Instructor") },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (candidate.reminderEnabled) {
                        "Notify ${candidate.reminderOffsetMinutes}m before class"
                    } else {
                        "Class notification off"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Switch(
                    checked = candidate.reminderEnabled,
                    onCheckedChange = { onChange(candidate.copy(reminderEnabled = it)) }
                )
            }
        }
    }
}

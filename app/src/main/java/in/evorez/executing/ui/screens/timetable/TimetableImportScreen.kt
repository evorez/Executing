package `in`.evorez.executing.ui.screens.timetable

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.domain.engine.ManualTimetableDraftSlot
import `in`.evorez.executing.domain.engine.ResolvedTimetableOccurrence
import `in`.evorez.executing.domain.engine.TimetableManualEditorEngine
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.TimetableSlotKind
import `in`.evorez.executing.domain.engine.TimetableSubjectPalette
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import `in`.evorez.executing.domain.model.TimetableInputSource
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class TimetableScreenTab {
    WEEKLY,
    EDITOR
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TimetableImportScreen(
    existingEntries: List<TimetableEntryEntity>,
    existingBlocks: List<PlannerBlockEntity>,
    todayIso: String,
    existingBatches: List<TimetableBatchEntity> = emptyList(),
    existingOverrides: List<TimetableOccurrenceOverrideEntity> = emptyList(),
    onBack: () -> Unit,
    onImportBatch: (
        batchName: String,
        sourceType: TimetableInputSource,
        entries: List<TimetableEntryEntity>,
        effectiveFromDateIso: String,
        effectiveUntilDateIso: String?
    ) -> Unit,
    onUpdateBatch: (
        batchId: Long,
        batchName: String,
        entries: List<TimetableEntryEntity>,
        effectiveFromDateIso: String,
        effectiveUntilDateIso: String?
    ) -> Unit = { _, _, _, _, _ -> },
    onSetBatchPaused: (Long, Boolean) -> Unit = { _, _ -> },
    onSetBatchArchived: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteBatch: (Long) -> Unit = {},
    onSkipOccurrenceDate: (Long, String) -> Unit = { _, _ -> },
    onUnskipOccurrenceDate: (Long, String) -> Unit = { _, _ -> },
    onEditSingleOccurrence: (Long, String, String, String, String, Int, Int) -> Unit = { _, _, _, _, _, _, _ -> },
    onEditFutureOccurrence: (Long, String, String, String, String, Int, Int, Boolean, Int) -> Unit = { _, _, _, _, _, _, _, _, _ -> }
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current
    val safeInsets = rememberSafeAreaInsets()
    val parsedToday = remember(todayIso) { runCatching { LocalDate.parse(todayIso) }.getOrDefault(LocalDate.now()) }

    var activeTab by rememberSaveable(existingBatches.isEmpty()) {
        mutableStateOf(if (existingBatches.isEmpty()) TimetableScreenTab.EDITOR else TimetableScreenTab.WEEKLY)
    }

    // Weekly schedule viewer state
    var selectedWeekday by rememberSaveable(parsedToday) { mutableIntStateOf(parsedToday.dayOfWeek.value) }
    var showArchivedBatches by rememberSaveable { mutableStateOf(false) }
    var editingOccurrence by remember { mutableStateOf<ResolvedTimetableOccurrence?>(null) }
    var batchPendingDelete by remember { mutableStateOf<TimetableBatchEntity?>(null) }

    // Manual timetable editor state
    var editingBatchId by rememberSaveable { mutableStateOf<Long?>(null) }
    var batchName by rememberSaveable { mutableStateOf("Semester Timetable") }
    var effectiveFromIso by rememberSaveable(todayIso) { mutableStateOf(todayIso) }
    var effectiveUntilIso by rememberSaveable { mutableStateOf<String?>(null) }
    var editorDay by rememberSaveable { mutableIntStateOf(DayOfWeek.MONDAY.value) }
    var nextSlotSeq by rememberSaveable { mutableIntStateOf(1) }
    var draftSlots by remember {
        mutableStateOf(
            listOf(
                ManualTimetableDraftSlot(
                    key = "slot_0",
                    slotKind = TimetableSlotKind.CLASS,
                    subject = "",
                    dayOfWeek = DayOfWeek.MONDAY.value,
                    startMinutes = 9 * 60,
                    endMinutes = 10 * 60,
                    colorKey = "COBALT"
                )
            )
        )
    }

    var showFromDatePicker by remember { mutableStateOf(false) }
    var showUntilDatePicker by remember { mutableStateOf(false) }
    var showDuplicateDayDialog by remember { mutableStateOf(false) }
    var showCopyMondayDialog by remember { mutableStateOf(false) }
    var slotEditorTarget by remember { mutableStateOf<ManualTimetableDraftSlot?>(null) }
    var slotEditorIsNew by remember { mutableStateOf(false) }

    fun startNewTimetableDraft() {
        editingBatchId = null
        batchName = "Semester Timetable"
        effectiveFromIso = todayIso
        effectiveUntilIso = null
        editorDay = DayOfWeek.MONDAY.value
        val key = "slot_${nextSlotSeq++}"
        draftSlots = listOf(
            ManualTimetableDraftSlot(
                key = key,
                slotKind = TimetableSlotKind.CLASS,
                subject = "",
                dayOfWeek = DayOfWeek.MONDAY.value,
                startMinutes = 9 * 60,
                endMinutes = 10 * 60,
                colorKey = "COBALT"
            )
        )
        activeTab = TimetableScreenTab.EDITOR
    }

    fun loadBatchIntoEditor(batch: TimetableBatchEntity) {
        val batchEntries = existingEntries.filter { it.batchId == batch.id && !it.isArchived }
        editingBatchId = batch.id
        batchName = batch.name
        effectiveFromIso = batch.startDateIso
        effectiveUntilIso = batch.endDateIso
        draftSlots = if (batchEntries.isEmpty()) {
            emptyList()
        } else {
            batchEntries.map { entry ->
                TimetableManualEditorEngine.fromExistingEntry(entry, "edit_${nextSlotSeq++}")
            }
        }
        editorDay = draftSlots.firstOrNull()?.dayOfWeek ?: DayOfWeek.MONDAY.value
        activeTab = TimetableScreenTab.EDITOR
    }

    val draftEntries = remember(draftSlots, effectiveFromIso, effectiveUntilIso) {
        draftSlots.mapNotNull { slot ->
            slot.toEntryOrNull(
                batchId = editingBatchId ?: 0L,
                effectiveFromDateIso = effectiveFromIso,
                effectiveUntilDateIso = effectiveUntilIso
            )
        }
    }

    val conflicts = remember(draftEntries, existingEntries, existingBatches, existingBlocks, parsedToday, editingBatchId) {
        TimetableScheduleResolver.detectConflicts(
            candidates = draftEntries,
            existingEntries = existingEntries,
            existingBatches = existingBatches,
            existingBlocks = existingBlocks,
            today = parsedToday,
            ignoreBatchId = editingBatchId
        )
    }

    val weeklySelectedDate = remember(parsedToday, selectedWeekday) {
        val monday = parsedToday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        monday.plusDays((selectedWeekday - 1).toLong())
    }

    val dayOccurrences = remember(weeklySelectedDate, existingBatches, existingEntries, existingOverrides) {
        TimetableScheduleResolver.occurrencesForDate(
            date = weeklySelectedDate,
            batches = existingBatches,
            entries = existingEntries,
            overrides = existingOverrides,
            includePaused = true,
            includeSkipped = true
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
    ) {
        ExecutingTopBar(
            title = if (activeTab == TimetableScreenTab.WEEKLY) "Class Timetable" else if (editingBatchId != null) "Edit Timetable" else "Manual Timetable",
            onBack = onBack,
            actions = {
                if (activeTab == TimetableScreenTab.WEEKLY) {
                    TextButton(onClick = { startNewTimetableDraft() }) {
                        Text(stringResource(R.string.ui_new_2), color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                } else if (existingBatches.isNotEmpty()) {
                    TextButton(onClick = { activeTab = TimetableScreenTab.WEEKLY }) {
                        Text(stringResource(R.string.ui_weekly), color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )

        // Mode switcher when user already has saved timetables
        if (existingBatches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = safeInsets.start + 16.dp,
                        end = safeInsets.end + 16.dp,
                        bottom = 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    TimetableScreenTab.WEEKLY to "Weekly Schedule",
                    TimetableScreenTab.EDITOR to if (editingBatchId != null) "Editing Batch" else "Manual Builder"
                ).forEach { (tab, label) ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (selected) colors.accent else colors.surfaceElevated,
                        border = BorderStroke(ExecutingBorders.standard, if (selected) colors.accent else colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clickable(role = Role.Tab) {
                                haptics.tabSelect()
                                activeTab = tab
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) colors.onAccent else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = safeInsets.start, end = safeInsets.end),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomClearance + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeTab == TimetableScreenTab.WEEKLY) {
                item(key = "weekly_day_strip") {
                    ExecutingCard(elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.ui_weekly_timetable),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textTertiary
                                )
                                Text(
                                    text = formatFriendlyDate(weeklySelectedDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DayOfWeek.entries.forEach { dow ->
                                    val selected = selectedWeekday == dow.value
                                    val countForDay = remember(dow, existingBatches, existingEntries, parsedToday) {
                                        val monday = parsedToday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                                        val d = monday.plusDays((dow.value - 1).toLong())
                                        TimetableScheduleResolver.occurrencesForDate(
                                            date = d,
                                            batches = existingBatches,
                                            entries = existingEntries,
                                            overrides = existingOverrides,
                                            includePaused = false,
                                            includeSkipped = false
                                        ).size
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        color = if (selected) colors.accent else colors.surfaceRecessed,
                                        border = BorderStroke(
                                            ExecutingBorders.standard,
                                            if (selected) colors.accent else colors.borderSubtle
                                        ),
                                        modifier = Modifier.clickable(role = Role.Tab) {
                                            haptics.tabSelect()
                                            selectedWeekday = dow.value
                                        }
                                    ) {
                                        Text(
                                            text = if (countForDay > 0) "${dow.name.take(3)} ($countForDay)" else dow.name.take(3),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) colors.onAccent else colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (dayOccurrences.isEmpty()) {
                    item(key = "weekly_empty_day") {
                        ExecutingCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "No classes on ${DayOfWeek.of(selectedWeekday).name.lowercase().replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(stringResource(R.string.ui_timetable_periods_appear_on_your_calendar_schedule_withou),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(dayOccurrences, key = { "occ_${it.entryId}_${it.dateIso}" }) { occ ->
                        val accentBarColor = TimetableSubjectPalette.resolveArgb(occ.colorKey)?.let(::Color) ?: colors.accent
                        ExecutingCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingOccurrence = occ },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (occ.isSkippedForDate || occ.isBatchPaused) colors.textTertiary else accentBarColor)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = occ.subject,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                textDecoration = if (occ.isSkippedForDate) TextDecoration.LineThrough else null
                                            ),
                                            color = if (occ.isSkippedForDate || occ.isBatchPaused) colors.textTertiary else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (occ.slotKind.isBreakOrLunch) {
                                            Surface(
                                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                                color = accentBarColor.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = occ.slotKind.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = accentBarColor,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (occ.isBatchPaused) {
                                            Text(stringResource(R.string.ui_paused), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                        } else if (occ.isSkippedForDate) {
                                            Text(stringResource(R.string.ui_skipped), style = MaterialTheme.typography.labelSmall, color = colors.danger)
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(formatTimeRange12Hour(occ.startMinutes, occ.endMinutes))
                                            if (occ.room.isNotBlank()) append(" · ${occ.room}")
                                            if (occ.instructor.isNotBlank()) append(" · ${occ.instructor}")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textSecondary
                                    )
                                }
                                if (occ.reminderEnabled && !occ.slotKind.isBreakOrLunch) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsActive,
                                        contentDescription = stringResource(R.string.a11y_class_reminder_enabled),
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        if (occ.isSkippedForDate) {
                                            onUnskipOccurrenceDate(occ.entryId, occ.dateIso)
                                        } else {
                                            onSkipOccurrenceDate(occ.entryId, occ.dateIso)
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (occ.isSkippedForDate) "Restore" else "Skip",
                                        color = if (occ.isSkippedForDate) colors.accent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Multiple Timetables Management Section
                item(key = "timetables_manager_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SAVED TIMETABLES (${existingBatches.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textTertiary
                        )
                        if (existingBatches.any { it.isArchived }) {
                            TextButton(onClick = { showArchivedBatches = !showArchivedBatches }) {
                                Text(
                                    text = if (showArchivedBatches) "Hide Archived" else "Show Archived",
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }

                val visibleBatches = existingBatches.filter { showArchivedBatches || !it.isArchived }
                items(visibleBatches, key = { "batch_${it.id}" }) { batch ->
                    val count = existingEntries.count { it.batchId == batch.id && !it.isArchived }
                    ExecutingCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = batch.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = buildString {
                                            append("$count periods · From ${batch.startDateIso}")
                                            if (!batch.endDateIso.isNullOrBlank()) append(" to ${batch.endDateIso}")
                                            if (batch.isPaused) append(" · Paused")
                                            if (batch.isArchived) append(" · Archived")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                IconButton(onClick = { loadBatchIntoEditor(batch) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_timetable), tint = colors.accent)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSetBatchPaused(batch.id, !batch.isPaused) },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Icon(
                                        imageVector = if (batch.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (batch.isPaused) "Resume" else "Pause", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onSetBatchArchived(batch.id, !batch.isArchived) },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (batch.isArchived) "Unarchive" else "Archive", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { batchPendingDelete = batch },
                                    modifier = Modifier.height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_timetable), tint = colors.danger, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                // MANUAL TIMETABLE EDITOR
                item(key = "manual_metadata") {
                    ExecutingCard(elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.ui_build_your_weekly_timetable),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_weekly_recurrence_within_semester_dates_timetable_periods),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            OutlinedTextField(
                                value = batchName,
                                onValueChange = { batchName = it.take(80) },
                                label = { Text(stringResource(R.string.ui_timetable_semester_name)) },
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
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    val d = runCatching { LocalDate.parse(effectiveFromIso) }.getOrNull()
                                    Text("Start: ${d?.let(::formatFriendlyDate) ?: effectiveFromIso}", color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { showUntilDatePicker = true },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    val untilLabel = effectiveUntilIso?.let { iso ->
                                        runCatching { formatFriendlyDate(LocalDate.parse(iso)) }.getOrDefault(iso)
                                    } ?: "Ongoing"
                                    Text("End: $untilLabel", color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (effectiveUntilIso != null) {
                                TextButton(
                                    onClick = { effectiveUntilIso = null },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(stringResource(R.string.ui_clear_end_date_keep_ongoing), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                }
                            }
                        }
                    }
                }

                // Weekday strip + Duplicate / Copy Monday efficiency tools
                item(key = "manual_day_controls") {
                    ExecutingCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DayOfWeek.entries.forEach { dow ->
                                    val selected = editorDay == dow.value
                                    val count = draftSlots.count { it.dayOfWeek == dow.value }
                                    Surface(
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        color = if (selected) colors.accent else colors.surfaceRecessed,
                                        border = BorderStroke(
                                            ExecutingBorders.standard,
                                            if (selected) colors.accent else colors.borderSubtle
                                        ),
                                        modifier = Modifier.clickable(role = Role.Tab) {
                                            haptics.tabSelect()
                                            editorDay = dow.value
                                        }
                                    ) {
                                        Text(
                                            text = if (count > 0) "${dow.name.take(3)} · $count" else dow.name.take(3),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) colors.onAccent else colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        val lastEnd = draftSlots
                                            .filter { it.dayOfWeek == editorDay }
                                            .maxOfOrNull { it.endMinutes }
                                            ?: (9 * 60)
                                        val nextStart = lastEnd.coerceAtMost(22 * 60)
                                        val nextEnd = (nextStart + 60).coerceAtMost(24 * 60)
                                        slotEditorTarget = ManualTimetableDraftSlot(
                                            key = "slot_${nextSlotSeq++}",
                                            slotKind = TimetableSlotKind.CLASS,
                                            subject = "",
                                            dayOfWeek = editorDay,
                                            startMinutes = nextStart,
                                            endMinutes = nextEnd,
                                            colorKey = TimetableSubjectPalette.options[draftSlots.size % TimetableSubjectPalette.options.size].key
                                        )
                                        slotEditorIsNew = true
                                    },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.ui_add_class), color = colors.textPrimary)
                                }

                                OutlinedButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        val lastEnd = draftSlots
                                            .filter { it.dayOfWeek == editorDay }
                                            .maxOfOrNull { it.endMinutes }
                                            ?: (12 * 60)
                                        val nextStart = lastEnd.coerceAtMost(22 * 60)
                                        val nextEnd = (nextStart + 30).coerceAtMost(24 * 60)
                                        slotEditorTarget = ManualTimetableDraftSlot(
                                            key = "brk_${nextSlotSeq++}",
                                            slotKind = TimetableSlotKind.BREAK,
                                            subject = "Short Break",
                                            dayOfWeek = editorDay,
                                            startMinutes = nextStart,
                                            endMinutes = nextEnd,
                                            colorKey = "AMBER"
                                        )
                                        slotEditorIsNew = true
                                    },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Icon(Icons.Outlined.Coffee, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.ui_add_break_lunch), color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = { showDuplicateDayDialog = true },
                                    enabled = draftSlots.any { it.dayOfWeek == editorDay },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.ui_duplicate_day), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(
                                    onClick = { showCopyMondayDialog = true },
                                    enabled = draftSlots.any { it.dayOfWeek == DayOfWeek.MONDAY.value },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.ui_copy_mon_to_days), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                if (conflicts.isNotEmpty()) {
                    item(key = "manual_conflicts") {
                        ExecutingCard {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "${conflicts.size} Schedule Conflict${if (conflicts.size == 1) "" else "s"} Detected",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.danger
                                    )
                                    conflicts.take(3).forEach { c ->
                                        Text(
                                            text = "${DayOfWeek.of(c.dayOfWeek).name.take(3)}: ${c.candidateSubject} overlaps with ${c.conflictingTitle} (${c.conflictSource})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val daySlots = draftSlots
                    .filter { it.dayOfWeek == editorDay }
                    .sortedWith(compareBy<ManualTimetableDraftSlot> { it.startMinutes }.thenBy { it.endMinutes })

                if (daySlots.isEmpty()) {
                    item(key = "manual_empty_day") {
                        ExecutingCard {
                            Text(
                                text = "No periods added for ${DayOfWeek.of(editorDay).name.lowercase().replaceFirstChar { it.uppercase() }}. Tap Add Class or Add Break/Lunch above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    items(daySlots, key = { it.key }) { slot ->
                        ManualPeriodCard(
                            slot = slot,
                            onEdit = {
                                slotEditorTarget = slot
                                slotEditorIsNew = false
                            },
                            onChange = { updated ->
                                draftSlots = draftSlots.map { if (it.key == updated.key) updated else it }
                            },
                            onRemove = {
                                draftSlots = draftSlots.filterNot { it.key == slot.key }
                            }
                        )
                    }
                }

                item(key = "manual_save_action") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                haptics.buttonPress()
                                val targetBatchId = editingBatchId
                                if (targetBatchId != null) {
                                    onUpdateBatch(
                                        targetBatchId,
                                        batchName,
                                        draftEntries,
                                        effectiveFromIso,
                                        effectiveUntilIso
                                    )
                                } else {
                                    onImportBatch(
                                        batchName,
                                        TimetableInputSource.MANUAL,
                                        draftEntries,
                                        effectiveFromIso,
                                        effectiveUntilIso
                                    )
                                }
                                editingBatchId = null
                                activeTab = TimetableScreenTab.WEEKLY
                            },
                            enabled = draftEntries.isNotEmpty(),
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
                                text = if (editingBatchId != null) {
                                    "Update Timetable (${draftEntries.size} periods)"
                                } else {
                                    "Save Timetable (${draftEntries.size} periods)"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (editingBatchId != null) {
                            OutlinedButton(
                                onClick = { startNewTimetableDraft() },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text(stringResource(R.string.ui_discard_edit_create_new), color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Period Add / Edit Dialog
    slotEditorTarget?.let { target ->
        ManualPeriodEditorDialog(
            initialSlot = target,
            isNew = slotEditorIsNew,
            onDismiss = { slotEditorTarget = null },
            onSave = { updatedSlot, applyDays ->
                val targetDays = if (slotEditorIsNew && applyDays.isNotEmpty()) applyDays else setOf(updatedSlot.dayOfWeek)
                val withoutCurrent = draftSlots.filterNot { it.key == target.key }
                val additions = targetDays.sorted().mapIndexed { idx, d ->
                    val k = if (idx == 0 && !slotEditorIsNew) updatedSlot.key else "slot_${nextSlotSeq++}"
                    updatedSlot.copy(key = k, dayOfWeek = d)
                }
                draftSlots = (withoutCurrent + additions).sortedWith(
                    compareBy<ManualTimetableDraftSlot> { it.dayOfWeek }.thenBy { it.startMinutes }.thenBy { it.endMinutes }
                )
                editorDay = targetDays.firstOrNull() ?: editorDay
                slotEditorTarget = null
            }
        )
    }

    // Duplicate Day Dialog
    if (showDuplicateDayDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicateDayDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    "Duplicate ${DayOfWeek.of(editorDay).name.lowercase().replaceFirstChar { it.uppercase() }}",
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.ui_choose_a_day_to_copy_all_periods_to), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    DayOfWeek.entries.filter { it.value != editorDay }.forEach { dow ->
                        OutlinedButton(
                            onClick = {
                                draftSlots = TimetableManualEditorEngine.duplicateDaySchedule(
                                    slots = draftSlots,
                                    sourceDay = editorDay,
                                    targetDay = dow.value,
                                    nextKey = { "dup_${nextSlotSeq++}" }
                                )
                                showDuplicateDayDialog = false
                                editorDay = dow.value
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text(dow.name.lowercase().replaceFirstChar { it.uppercase() }, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDuplicateDayDialog = false }) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    // Copy Monday to Selected Days Dialog
    if (showCopyMondayDialog) {
        var selectedTargets by remember { mutableStateOf(setOf(2, 3, 4, 5)) }
        AlertDialog(
            onDismissRequest = { showCopyMondayDialog = false },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.ui_copy_monday_to_days), color = colors.textPrimary) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayOfWeek.entries.filter { it.value != DayOfWeek.MONDAY.value }.forEach { dow ->
                        val active = dow.value in selectedTargets
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accent else colors.surfaceRecessed,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier.clickable {
                                selectedTargets = if (active) selectedTargets - dow.value else selectedTargets + dow.value
                            }
                        ) {
                            Text(
                                text = dow.name.take(3),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) colors.onAccent else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedTargets.isNotEmpty(),
                    onClick = {
                        draftSlots = TimetableManualEditorEngine.copyMondayToSelectedDays(
                            slots = draftSlots,
                            targetDays = selectedTargets,
                            nextKey = { "mon_${nextSlotSeq++}" }
                        )
                        showCopyMondayDialog = false
                    }
                ) {
                    Text(stringResource(R.string.ui_copy_schedule), color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCopyMondayDialog = false }) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    // Occurrence edit dialog (This Date / Future Dates / Skip)
    editingOccurrence?.let { occ ->
        TimetableWeeklyOccurrenceDialog(
            occurrence = occ,
            onDismiss = { editingOccurrence = null },
            onSkipDate = {
                onSkipOccurrenceDate(occ.entryId, occ.dateIso)
                editingOccurrence = null
            },
            onSaveSingle = { subj, rm, inst, st, en ->
                onEditSingleOccurrence(occ.entryId, occ.dateIso, subj, rm, inst, st, en)
                editingOccurrence = null
            },
            onSaveFuture = { subj, rm, inst, st, en, rem, off ->
                onEditFutureOccurrence(occ.entryId, occ.dateIso, subj, rm, inst, st, en, rem, off)
                editingOccurrence = null
            }
        )
    }

    // Delete batch confirmation
    batchPendingDelete?.let { batch ->
        AlertDialog(
            onDismissRequest = { batchPendingDelete = null },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.ui_delete_timetable), color = colors.textPrimary) },
            text = { Text("Delete \"${batch.name}\" and all its recurring periods? Habit scores and streaks remain untouched.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteBatch(batch.id)
                    if (editingBatchId == batch.id) editingBatchId = null
                    batchPendingDelete = null
                }) {
                    Text(stringResource(R.string.a11y_delete), color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { batchPendingDelete = null }) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
            }
        )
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
                }) { Text(stringResource(R.string.ui_select), color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showFromDatePicker = false }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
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
                }) { Text(stringResource(R.string.ui_select), color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showUntilDatePicker = false }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
            }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun ManualPeriodCard(
    slot: ManualTimetableDraftSlot,
    onEdit: () -> Unit,
    onChange: (ManualTimetableDraftSlot) -> Unit,
    onRemove: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val colorBar = TimetableSubjectPalette.resolveArgb(slot.colorKey)?.let(::Color) ?: colors.accent
    ExecutingCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEdit() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colorBar)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = slot.subject.ifBlank {
                                when (slot.slotKind) {
                                    TimetableSlotKind.BREAK -> "Break"
                                    TimetableSlotKind.LUNCH -> "Lunch Break"
                                    TimetableSlotKind.CLASS -> "Tap to set subject"
                                }
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (slot.subject.isBlank() && slot.slotKind == TimetableSlotKind.CLASS) colors.textTertiary else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (slot.slotKind.isBreakOrLunch) {
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = colorBar.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = slot.slotKind.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorBar,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(formatTimeRange12Hour(slot.startMinutes, slot.endMinutes))
                            if (!slot.slotKind.isBreakOrLunch && slot.room.isNotBlank()) append(" · ${slot.room}")
                            if (!slot.slotKind.isBreakOrLunch && slot.instructor.isNotBlank()) append(" · ${slot.instructor}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
                if (!slot.slotKind.isBreakOrLunch) {
                    IconButton(
                        onClick = { onChange(slot.copy(reminderEnabled = !slot.reminderEnabled)) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (slot.reminderEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                            contentDescription = stringResource(R.string.a11y_toggle_class_reminder),
                            tint = if (slot.reminderEnabled) colors.accent else colors.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_period), tint = colors.accent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_remove_period), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualPeriodEditorDialog(
    initialSlot: ManualTimetableDraftSlot,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ManualTimetableDraftSlot, Set<Int>) -> Unit
) {
    val colors = ExecutingTheme.colors
    var slotKind by remember(initialSlot) { mutableStateOf(initialSlot.slotKind) }
    var subject by remember(initialSlot) { mutableStateOf(initialSlot.subject) }
    var room by remember(initialSlot) { mutableStateOf(initialSlot.room) }
    var instructor by remember(initialSlot) { mutableStateOf(initialSlot.instructor) }
    var selectedDays by remember(initialSlot) { mutableStateOf(setOf(initialSlot.dayOfWeek)) }
    var startMin by remember(initialSlot) { mutableIntStateOf(initialSlot.startMinutes) }
    var endMin by remember(initialSlot) { mutableIntStateOf(initialSlot.endMinutes) }
    var colorKey by remember(initialSlot) { mutableStateOf(initialSlot.colorKey) }
    var reminderEnabled by remember(initialSlot) { mutableStateOf(initialSlot.reminderEnabled) }
    var reminderOffset by remember(initialSlot) { mutableIntStateOf(initialSlot.reminderOffsetMinutes) }
    var timePickerIsStart by remember { mutableStateOf<Boolean?>(null) }

    val canSave = slotKind.isBreakOrLunch || subject.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = if (isNew) "Add Period" else "Edit Period",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Slot Kind: Class / Break / Lunch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimetableSlotKind.entries.forEach { kind ->
                        val active = slotKind == kind
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accent else colors.surfaceRecessed,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    slotKind = kind
                                    if (kind == TimetableSlotKind.BREAK && subject.isBlank()) subject = "Short Break"
                                    if (kind == TimetableSlotKind.LUNCH && subject.isBlank()) subject = "Lunch Break"
                                    if (kind.isBreakOrLunch) reminderEnabled = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (kind == TimetableSlotKind.BREAK) {
                                    Icon(Icons.Outlined.Coffee, contentDescription = null, modifier = Modifier.size(13.dp), tint = if (active) colors.onAccent else colors.textSecondary)
                                    Spacer(Modifier.width(4.dp))
                                } else if (kind == TimetableSlotKind.LUNCH) {
                                    Icon(Icons.Outlined.Restaurant, contentDescription = null, modifier = Modifier.size(13.dp), tint = if (active) colors.onAccent else colors.textSecondary)
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = kind.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) colors.onAccent else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text(if (slotKind.isBreakOrLunch) "Slot Label" else "Subject *") },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!slotKind.isBreakOrLunch) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = room,
                            onValueChange = { room = it.take(40) },
                            label = { Text(stringResource(R.string.ui_classroom_opt)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = instructor,
                            onValueChange = { instructor = it.take(60) },
                            label = { Text(stringResource(R.string.ui_teacher_opt)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Weekday selection
                Text(
                    text = if (isNew) "Repeat on Days" else "Weekday",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DayOfWeek.entries.forEach { dow ->
                        val active = dow.value in selectedDays
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accentSoft else colors.surfaceRecessed,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier.clickable {
                                selectedDays = if (isNew) {
                                    if (active && selectedDays.size > 1) selectedDays - dow.value else selectedDays + dow.value
                                } else {
                                    setOf(dow.value)
                                }
                            }
                        ) {
                            Text(
                                // Locale-aware short day name; "MON" was English-only in a 4-language app.
                                text = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Time pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { timePickerIsStart = true },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accent)
                        Spacer(Modifier.width(4.dp))
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = stringResource(R.string.ui_period_start),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Text(formatTime12Hour(startMin), color = colors.textPrimary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = { timePickerIsStart = false },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accent)
                        Spacer(Modifier.width(4.dp))
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = stringResource(R.string.ui_period_end),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Text(formatTime12Hour(endMin), color = colors.textPrimary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Subject color picker
                Text(stringResource(R.string.ui_color), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimetableSubjectPalette.options.forEach { opt ->
                        val selected = colorKey == opt.key
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(opt.argbLong))
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) colors.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorKey = opt.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Outlined.Check, contentDescription = opt.label, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                if (!slotKind.isBreakOrLunch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (reminderEnabled) "Remind ${reminderOffset}m before" else "Class reminder",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                    if (reminderEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 15, 30).forEach { mins ->
                                val active = reminderOffset == mins
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (active) colors.accentSoft else colors.surfaceRecessed,
                                    border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                                    modifier = Modifier.clickable { reminderOffset = mins }
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val safeDay = selectedDays.firstOrNull() ?: initialSlot.dayOfWeek
                    onSave(
                        initialSlot.copy(
                            slotKind = slotKind,
                            subject = subject.trim().ifBlank { slotKind.label },
                            room = room.trim(),
                            instructor = instructor.trim(),
                            dayOfWeek = safeDay,
                            startMinutes = startMin,
                            endMinutes = endMin,
                            colorKey = colorKey,
                            reminderEnabled = reminderEnabled,
                            reminderOffsetMinutes = reminderOffset
                        ),
                        selectedDays
                    )
                }
            ) {
                Text(stringResource(R.string.ui_save), color = if (canSave) colors.accent else colors.textTertiary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )

    timePickerIsStart?.let { isStart ->
        ExecutingTimePickerDialog(
            initialMinutes = if (isStart) startMin else endMin,
            title = if (isStart) "Start Time" else "End Time",
            taskTitle = subject.ifBlank { slotKind.label },
            onDismiss = { timePickerIsStart = null },
            onConfirm = { h, m ->
                val mins = h * 60 + m
                if (isStart) {
                    startMin = mins.coerceIn(0, 1430)
                    if (endMin <= startMin + 5) {
                        endMin = (startMin + 60).coerceAtMost(1440)
                    }
                } else {
                    endMin = mins.coerceIn(startMin + 5, 1440)
                }
                timePickerIsStart = null
            }
        )
    }
}

@Composable
private fun TimetableWeeklyOccurrenceDialog(
    occurrence: ResolvedTimetableOccurrence,
    onDismiss: () -> Unit,
    onSkipDate: () -> Unit,
    onSaveSingle: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int) -> Unit,
    onSaveFuture: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int, reminderEnabled: Boolean, reminderOffset: Int) -> Unit
) {
    val colors = ExecutingTheme.colors
    var subject by remember(occurrence) { mutableStateOf(occurrence.subject) }
    var room by remember(occurrence) { mutableStateOf(occurrence.room) }
    var instructor by remember(occurrence) { mutableStateOf(occurrence.instructor) }
    var startMin by remember(occurrence) { mutableIntStateOf(occurrence.startMinutes) }
    var endMin by remember(occurrence) { mutableIntStateOf(occurrence.endMinutes) }
    var applyFuture by remember { mutableStateOf(false) }
    var reminderEnabled by remember(occurrence) { mutableStateOf(occurrence.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Edit Period (${occurrence.dateIso})", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text(stringResource(R.string.ui_subject_label)) },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!occurrence.slotKind.isBreakOrLunch) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = room,
                            onValueChange = { room = it.take(40) },
                            label = { Text(stringResource(R.string.ui_classroom)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = instructor,
                            onValueChange = { instructor = it.take(60) },
                            label = { Text(stringResource(R.string.ui_teacher)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { startMin = (startMin - 15).coerceAtLeast(0) }) {
                        Text("-15m (${formatTime12Hour(startMin)})", color = colors.accent)
                    }
                    TextButton(onClick = { endMin = (endMin + 15).coerceAtMost(1440) }) {
                        Text("+15m (${formatTime12Hour(endMin)})", color = colors.accent)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (!applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (!applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = false }
                    ) {
                        Text(stringResource(R.string.ui_this_date_only), style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = true }
                    ) {
                        Text(stringResource(R.string.ui_this_future), style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
                if (applyFuture && !occurrence.slotKind.isBreakOrLunch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_class_reminder), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }
                TextButton(onClick = onSkipDate) {
                    Text("Skip ${occurrence.dateIso}", color = colors.danger)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = subject.isNotBlank(),
                onClick = {
                    if (applyFuture) {
                        onSaveFuture(subject, room, instructor, startMin, endMin, reminderEnabled, occurrence.reminderOffsetMinutes)
                    } else {
                        onSaveSingle(subject, room, instructor, startMin, endMin)
                    }
                }
            ) {
                Text(stringResource(R.string.ui_save), color = colors.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )
}

package `in`.evorez.executing.ui.screens.inbox

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Today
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.InboxFilter
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun EveningInboxReviewPromptCard(
    pendingCount: Int,
    onReviewNow: () -> Unit,
    onDismissToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    ExecutingCard(
        elevated = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Evening Inbox Review",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "$pendingCount unscheduled item${if (pendingCount == 1) "" else "s"} waiting. Decide what becomes a task, habit, or journal note.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismissToday,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    border = BorderStroke(ExecutingBorders.standard, colors.border)
                ) {
                    Text("Skip Tonight", color = colors.textSecondary)
                }
                Button(
                    onClick = onReviewNow,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text("Review ($pendingCount)", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    items: List<InboxItemEntity>,
    todayIso: String,
    isEveningReviewMode: Boolean = false,
    onBack: () -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenSmartImport: () -> Unit,
    onUpdateItem: (InboxItemEntity) -> Unit,
    onTogglePin: (Long) -> Unit,
    onDeleteItem: (InboxItemEntity) -> Unit,
    onBulkDelete: (List<Long>) -> Unit,
    onBulkSetKind: (List<Long>, InboxItemKind) -> Unit,
    onConvertToTasks: (List<InboxItemEntity>, targetDateIso: String, isTopThree: Boolean) -> Unit,
    onConvertToHabit: (InboxItemEntity, ScheduleType) -> Unit,
    onConvertToJournal: (List<InboxItemEntity>, dateIso: String) -> Unit,
    onDismissEveningReview: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val bottomClearance = LocalExecutingBottomClearance.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(InboxFilter.ALL) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var editingItem by remember { mutableStateOf<InboxItemEntity?>(null) }
    var pickDateItems by remember { mutableStateOf<List<InboxItemEntity>?>(null) }
    var habitConvertItem by remember { mutableStateOf<InboxItemEntity?>(null) }

    val filteredItems = remember(items, filter, query) {
        InboxEngine.filterAndSort(items, filter, query)
    }
    val selectedItems = remember(filteredItems, selectedIds) {
        filteredItems.filter { it.id in selectedIds }
    }
    val tomorrowIso = remember(todayIso) {
        runCatching { LocalDate.parse(todayIso).plusDays(1).toString() }.getOrDefault(todayIso)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = if (isEveningReviewMode) "Evening Inbox Review" else "Brain Dump Inbox",
            onBack = onBack,
            actions = {
                TextButton(onClick = onOpenSmartImport) {
                    Text("Import", color = colors.accent)
                }
                IconButton(
                    onClick = onOpenQuickCapture,
                    modifier = Modifier.semantics { contentDescription = "Quick Capture to Inbox" }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.textPrimary)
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
            if (isEveningReviewMode && items.isNotEmpty()) {
                item {
                    ExecutingCard(elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Evening Triage (${items.size} waiting)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Schedule what matters for tomorrow, turn repeats into habits, or move reflections to Journal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            TextButton(onClick = onDismissEveningReview) {
                                Text("Done", color = colors.accent)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search thoughts, links, or notes...") },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        InboxFilter.ALL to "All (${items.size})",
                        InboxFilter.TASKS to "Tasks",
                        InboxFilter.THOUGHTS to "Thoughts",
                        InboxFilter.READ_LATER to "Read Later",
                        InboxFilter.LINKS to "Links",
                        InboxFilter.PINNED to "Pinned"
                    )
                    filters.forEach { (f, label) ->
                        val active = filter == f
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accentSoft else colors.surfaceElevated,
                            border = BorderStroke(ExecutingBorders.standard, if (active) colors.accent else colors.border),
                            modifier = Modifier.clickable(role = Role.Tab) {
                                haptics.tabSelect()
                                filter = f
                            }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (active) colors.textPrimary else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            if (selectedItems.isNotEmpty()) {
                item {
                    ExecutingCard(elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedItems.size} selected",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                TextButton(onClick = { selectedIds = emptySet() }) {
                                    Text("Clear", color = colors.textSecondary)
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onConvertToTasks(selectedItems, todayIso, false)
                                        selectedIds = emptySet()
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) { Text("Today", color = colors.textPrimary) }
                                OutlinedButton(
                                    onClick = {
                                        onConvertToTasks(selectedItems, tomorrowIso, false)
                                        selectedIds = emptySet()
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) { Text("Tomorrow", color = colors.textPrimary) }
                                OutlinedButton(
                                    onClick = { pickDateItems = selectedItems },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) { Text("Pick Date", color = colors.textPrimary) }
                                OutlinedButton(
                                    onClick = {
                                        onConvertToJournal(selectedItems, todayIso)
                                        selectedIds = emptySet()
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) { Text("Journal", color = colors.textPrimary) }
                                OutlinedButton(
                                    onClick = {
                                        onBulkSetKind(selectedItems.map { it.id }, InboxItemKind.READ_LATER)
                                        selectedIds = emptySet()
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) { Text("Read Later", color = colors.textPrimary) }
                                OutlinedButton(
                                    onClick = {
                                        onBulkDelete(selectedItems.map { it.id })
                                        selectedIds = emptySet()
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) { Text("Delete", color = colors.danger) }
                            }
                        }
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    ExecutingCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (items.isEmpty()) "Inbox Zero" else "No matching items",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (items.isEmpty()) {
                                    "Your Brain Dump Inbox stays completely separate from stats and streaks until you schedule something."
                                } else {
                                    "Try clearing your search or choosing a different filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onOpenQuickCapture,
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                )
                            ) {
                                Text("Quick Capture")
                            }
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    val isChecked = item.id in selectedIds
                    InboxItemCard(
                        item = item,
                        isSelected = isChecked,
                        onToggleSelect = {
                            haptics.tabSelect()
                            selectedIds = if (isChecked) selectedIds - item.id else selectedIds + item.id
                        },
                        onTogglePin = {
                            haptics.tabSelect()
                            onTogglePin(item.id)
                        },
                        onEdit = { editingItem = item },
                        onDelete = { onDeleteItem(item) },
                        onScheduleToday = { onConvertToTasks(listOf(item), todayIso, false) },
                        onScheduleTomorrow = { onConvertToTasks(listOf(item), tomorrowIso, false) },
                        onPickDate = { pickDateItems = listOf(item) },
                        onConvertHabit = { habitConvertItem = item },
                        onConvertJournal = { onConvertToJournal(listOf(item), todayIso) },
                        onOpenUrl = { url ->
                            val safe = InboxEngine.extractSafeHttpUrl(url)
                            if (safe != null) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
                                }.onFailure {
                                    Toast.makeText(context, "No app available to open link", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    editingItem?.let { target ->
        InboxEditDialog(
            item = target,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                onUpdateItem(updated)
                editingItem = null
            }
        )
    }

    pickDateItems?.let { list ->
        val initialMillis = remember(todayIso) {
            runCatching {
                LocalDate.parse(todayIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrElse { System.currentTimeMillis() }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickDateItems = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onConvertToTasks(list, picked.toString(), false)
                            selectedIds = emptySet()
                        }
                        pickDateItems = null
                    }
                ) {
                    Text("Select", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickDateItems = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        ) {
            androidx.compose.material3.DatePicker(state = datePickerState)
        }
    }

    habitConvertItem?.let { item ->
        AlertDialog(
            onDismissRequest = { habitConvertItem = null },
            containerColor = colors.surface,
            title = { Text("Convert to Habit", color = colors.textPrimary) },
            text = {
                Text(
                    text = "Create a recurring habit from \"${item.content.take(60)}\". Past days remain untouched with zero artificial completions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConvertToHabit(item, ScheduleType.DAILY)
                        habitConvertItem = null
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Daily Habit") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { habitConvertItem = null }) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                    OutlinedButton(
                        onClick = {
                            onConvertToHabit(item, ScheduleType.WEEKLY_FREQUENCY)
                            habitConvertItem = null
                        },
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text("Weekly", color = colors.textPrimary) }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InboxItemCard(
    item: InboxItemEntity,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onScheduleToday: () -> Unit,
    onScheduleTomorrow: () -> Unit,
    onPickDate: () -> Unit,
    onConvertHabit: () -> Unit,
    onConvertJournal: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val colors = ExecutingTheme.colors
    ExecutingCard(elevated = item.isPinned || isSelected) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                IconButton(
                    onClick = onToggleSelect,
                    modifier = Modifier
                        .size(40.dp)
                        .semantics { contentDescription = if (isSelected) "Deselect item" else "Select item" }
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (isSelected) colors.accent else colors.textSecondary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onEdit),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InboxBadge(label = kindBadgeText(item.itemKind))
                        if (item.sourceType == InboxSourceType.SHARE) {
                            InboxBadge(label = "Shared")
                        }
                        if (item.isPinned) {
                            InboxBadge(label = "Pinned", highlighted = true)
                        }
                    }
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.note.isNotBlank()) {
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InboxEngine.extractSafeHttpUrlOrNull(item.content)?.let { url ->
                        Row(
                            modifier = Modifier
                                .clickable { onOpenUrl(url) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = url,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(40.dp)
                            .semantics { contentDescription = if (item.isPinned) "Unpin item" else "Pin item" }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = if (item.isPinned) colors.accent else colors.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit item", tint = colors.textSecondary)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete item", tint = colors.textSecondary)
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickTriagePill(icon = Icons.Outlined.Today, label = "Today", onClick = onScheduleToday)
                QuickTriagePill(icon = Icons.Outlined.CalendarToday, label = "Tomorrow", onClick = onScheduleTomorrow)
                QuickTriagePill(icon = Icons.Outlined.CalendarToday, label = "Date", onClick = onPickDate)
                QuickTriagePill(icon = Icons.Outlined.Repeat, label = "Habit", onClick = onConvertHabit)
                QuickTriagePill(icon = Icons.Outlined.Book, label = "Journal", onClick = onConvertJournal)
            }
        }
    }
}

@Composable
private fun QuickTriagePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = colors.surfaceElevated,
        border = BorderStroke(ExecutingBorders.standard, colors.border),
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun InboxBadge(label: String, highlighted: Boolean = false) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = if (highlighted) colors.accentSoft else colors.surfaceElevated,
        border = BorderStroke(0.5.dp, if (highlighted) colors.accent else colors.border)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) colors.accent else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InboxEditDialog(
    item: InboxItemEntity,
    onDismiss: () -> Unit,
    onSave: (InboxItemEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    var content by remember(item.id) { mutableStateOf(item.content) }
    var note by remember(item.id) { mutableStateOf(item.note) }
    var kind by remember(item.id) { mutableStateOf(item.itemKind) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Edit Inbox Item", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(InboxEngine.MAX_ITEM_CHARS) },
                    label = { Text("Text") },
                    minLines = 2,
                    maxLines = 4,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(InboxEngine.MAX_NOTE_CHARS) },
                    label = { Text("Note") },
                    maxLines = 3,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InboxItemKind.entries.forEach { k ->
                        val active = k == kind
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accentSoft else colors.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier.clickable { kind = k }
                        ) {
                            Text(
                                text = kindBadgeText(k),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.textPrimary else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = InboxEngine.sanitizeText(content)
                    if (clean.isNotBlank()) {
                        onSave(
                            item.copy(
                                content = clean,
                                note = InboxEngine.sanitizeText(note, InboxEngine.MAX_NOTE_CHARS),
                                itemKind = kind,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

private fun kindBadgeText(kind: InboxItemKind): String = when (kind) {
    InboxItemKind.TASK_DRAFT -> "Task"
    InboxItemKind.THOUGHT -> "Thought"
    InboxItemKind.READ_LATER -> "Read Later"
    InboxItemKind.LINK -> "Link"
}

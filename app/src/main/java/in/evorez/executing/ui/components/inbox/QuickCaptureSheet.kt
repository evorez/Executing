package `in`.evorez.executing.ui.components.inbox

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureSheet(
    initialText: String = "",
    initialKind: InboxItemKind? = null,
    todayIso: String = LocalDate.now().toString(),
    onDismiss: () -> Unit,
    onSaveToInbox: (rawText: String, kind: InboxItemKind?, note: String, splitMultiline: Boolean) -> Unit,
    onSaveAndScheduleNow: (rawText: String, note: String, targetDateIso: String) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }

    var text by remember(initialText) { mutableStateOf(initialText) }
    var note by remember { mutableStateOf("") }
    var showNote by remember { mutableStateOf(false) }
    var selectedKind by remember(initialKind) { mutableStateOf<InboxItemKind?>(initialKind) }
    var splitMultiline by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val multilineCandidates = remember(text) { InboxEngine.splitMultilineCapture(text) }
    val autoDetectedKind = remember(text) { InboxEngine.classify(text) }
    val activeKind = selectedKind ?: autoDetectedKind

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = ExecutingRadii.xl, topEnd = ExecutingRadii.xl)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.shortcut_quick_capture_short),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(stringResource(R.string.ui_save_now_without_picking_a_date_or_time),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.a11y_close), color = colors.textSecondary)
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it.take(InboxEngine.MAX_ITEM_CHARS * 4)
                    errorText = null
                },
                placeholder = { Text(stringResource(R.string.ui_capture_a_thought_task_link_or_reminder)) },
                minLines = 2,
                maxLines = 5,
                colors = executingTextFieldColors(),
                shape = RoundedCornerShape(ExecutingRadii.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    null to "Auto (${kindLabel(autoDetectedKind)})",
                    InboxItemKind.TASK_DRAFT to "Task",
                    InboxItemKind.THOUGHT to "Thought",
                    InboxItemKind.READ_LATER to "Read Later",
                    InboxItemKind.LINK to "Link"
                )
                options.forEach { (kindOpt, label) ->
                    val isSelected = selectedKind == kindOpt
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (isSelected) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(
                            ExecutingBorders.standard,
                            if (isSelected) colors.accent else colors.border
                        ),
                        modifier = Modifier
                            .semantics { contentDescription = "Capture type $label" }
                            .clickable(role = Role.RadioButton) {
                                haptics.tabSelect()
                                selectedKind = kindOpt
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (multilineCandidates.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Split ${multilineCandidates.size} lines into separate items",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = splitMultiline,
                        onCheckedChange = {
                            haptics.tabSelect()
                            splitMultiline = it
                        }
                    )
                }
            }

            if (showNote) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(InboxEngine.MAX_NOTE_CHARS) },
                    label = { Text(stringResource(R.string.ui_optional_context_or_note)) },
                    singleLine = false,
                    maxLines = 3,
                    colors = executingTextFieldColors(),
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                TextButton(
                    onClick = { showNote = true },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(stringResource(R.string.ui_add_optional_note), color = colors.accent)
                }
            }

            errorText?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.danger
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clean = InboxEngine.sanitizeText(text)
                        if (clean.isBlank()) {
                            errorText = "Write something to schedule."
                            return@OutlinedButton
                        }
                        haptics.buttonPress()
                        onSaveAndScheduleNow(clean, note.trim(), todayIso)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    border = BorderStroke(ExecutingBorders.standard, colors.border)
                ) {
                    Text(stringResource(R.string.ui_schedule_today), color = colors.textPrimary)
                }

                Button(
                    onClick = {
                        val clean = InboxEngine.sanitizeText(text, InboxEngine.MAX_ITEM_CHARS * 4)
                        if (clean.isBlank()) {
                            errorText = "Write something before saving."
                            return@Button
                        }
                        haptics.buttonPress()
                        onSaveToInbox(clean, activeKind, note.trim(), splitMultiline && multilineCandidates.size > 1)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(
                        text = if (splitMultiline && multilineCandidates.size > 1) {
                            "Save ${multilineCandidates.size} to Inbox"
                        } else {
                            "Save to Inbox"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

private fun kindLabel(kind: InboxItemKind): String = when (kind) {
    InboxItemKind.TASK_DRAFT -> "Task"
    InboxItemKind.THOUGHT -> "Thought"
    InboxItemKind.READ_LATER -> "Read Later"
    InboxItemKind.LINK -> "Link"
}

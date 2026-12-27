package `in`.evorez.executing.ui.screens.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.OnboardingPriorityArea
import `in`.evorez.executing.domain.engine.OnboardingStarterDraft
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.text.DateFormat
import java.util.Date

@Composable
internal fun OnboardingPage4FirstMission(
    selectedEdition: AppEdition,
    selectedBase: BaseAppearance,
    editionStyle: OnboardingEditionSurfaceStyle,
    selectedPersonaId: String,
    draftHabits: List<OnboardingStarterDraft>,
    selectedHabitIds: List<String>,
    isSubmitting: Boolean,
    onboardingError: String?,
    onDismissError: () -> Unit,
    onSelectPersona: (String) -> Unit,
    onToggleHabit: (String) -> Unit,
    onRenameHabit: (String, String) -> Unit,
    onAdjustTarget: (String, Int) -> Unit,
    onChangeSchedule: (String, `in`.evorez.executing.domain.model.ScheduleType, Int, Int) -> Unit,
    onChangeAppearance: (String, String, String) -> Unit,
    onAddCustomHabit: (String) -> Unit,
    onStartEmpty: () -> Unit,
    onStartExecuting: () -> Unit
) {
    val milestone = remember { OnboardingEngine.sevenDayMilestonePreview() }
    val editionTitle = remember(selectedEdition) {
        OnboardingEngine.editionCatalog().firstOrNull { it.edition == selectedEdition }?.title ?: "Classic"
    }
    val baseLabel = when (selectedBase) {
        BaseAppearance.WHITE -> "Light"
        BaseAppearance.AMOLED -> "Dark"
        BaseAppearance.SYSTEM -> "System"
    }
    var editingHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingText by rememberSaveable { mutableStateOf("") }
    var expandedHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddCustom by rememberSaveable { mutableStateOf(false) }
    var customHabitName by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_your_first_mission),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = editionStyle.accent
                )
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = editionStyle.accentSoft,
                    border = BorderStroke(1.dp, editionStyle.accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "$editionTitle · $baseLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = editionStyle.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(stringResource(R.string.ui_start_small),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = editionStyle.headerFont,
                    fontWeight = FontWeight.Bold
                ),
                color = editionStyle.inkPrimary
            )

            Text(stringResource(R.string.ui_toggle_rename_or_customize_your_starter_plan_you_can_edit),
                style = MaterialTheme.typography.bodyMedium,
                color = editionStyle.inkSecondary
            )

            // 7-day milestone preview grounded in DisciplineRank.INITIATE
            Surface(
                shape = RoundedCornerShape(editionStyle.cardRadius),
                color = editionStyle.accentSoft,
                border = BorderStroke(1.dp, editionStyle.accent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    `in`.evorez.executing.ui.components.DisciplineRankBadge(
                        rank = `in`.evorez.executing.domain.engine.DisciplineRank.INITIATE,
                        size = 48.dp,
                        unlocked = true,
                        showLockIndicator = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = milestone.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = editionStyle.inkPrimary
                        )
                        Text(
                            text = "${milestone.subtitle} · Unlocks after ${milestone.targetDays} qualifying days",
                            style = MaterialTheme.typography.bodySmall,
                            color = editionStyle.inkSecondary
                        )
                    }
                }
            }

            // Persona Starter Pack selector (no extra questionnaire)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val personaChoices = listOf(
                    "recommended" to "Recommended",
                    "student" to "Student",
                    "developer" to "Developer",
                    "fitness" to "Fitness",
                    "creator" to "Creator",
                    "minimalist" to "Minimalist",
                    "custom" to "Build Your Own"
                )
                personaChoices.forEach { (pid, label) ->
                    val active = selectedPersonaId == pid
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (active) editionStyle.accent else editionStyle.cardAltBg,
                        border = BorderStroke(1.dp, if (active) editionStyle.accent else editionStyle.border),
                        modifier = Modifier.clickable { onSelectPersona(pid) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) editionStyle.onAccent else editionStyle.inkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val p4Policy = ExecutingTheme.motionPolicy
                draftHabits.forEach { draft ->
                    val isSelected = draft.id in selectedHabitIds
                    val isEditing = editingHabitId == draft.id
                    val cardBg by androidx.compose.animation.animateColorAsState(
                        targetValue = if (isSelected) editionStyle.cardBg else editionStyle.cardAltBg,
                        animationSpec = ExecutingMotionTokens.microSpec(p4Policy),
                        label = "p4CardBg"
                    )
                    val cardBorder by androidx.compose.animation.animateColorAsState(
                        targetValue = if (isSelected) editionStyle.accent else editionStyle.border,
                        animationSpec = ExecutingMotionTokens.microSpec(p4Policy),
                        label = "p4CardBorder"
                    )
                    val checkScale by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.85f,
                        animationSpec = ExecutingMotionTokens.pressSpring(p4Policy),
                        label = "p4CheckScale"
                    )
                    Surface(
                        shape = RoundedCornerShape(editionStyle.cardRadius),
                        color = cardBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = cardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = "Toggle ${draft.name}"
                                        }
                                        .clickable(role = Role.Checkbox) { onToggleHabit(draft.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale
                                                scaleY = checkScale
                                            }
                                            .clip(CircleShape)
                                            .background(if (isSelected) editionStyle.accent else Color.Transparent)
                                            .border(1.5.dp, if (isSelected) editionStyle.accent else editionStyle.border, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = editionStyle.onAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                if (isEditing) {
                                    OutlinedTextField(
                                        value = editingText,
                                        onValueChange = { editingText = it },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (editingText.trim().isNotEmpty()) {
                                                    onRenameHabit(draft.id, editingText.trim())
                                                }
                                                editingHabitId = null
                                            }
                                        ),
                                        colors = executingTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (editingText.trim().isNotEmpty()) {
                                                onRenameHabit(draft.id, editingText.trim())
                                            }
                                            editingHabitId = null
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_save_name), tint = editionStyle.accent)
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { onToggleHabit(draft.id) },
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = draft.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = editionStyle.inkPrimary
                                        )
                                        val schedSuffix = when {
                                            draft.scheduleType == `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS && draft.scheduleDaysMask == 0b0011111 -> "weekdays"
                                            draft.scheduleType == `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY -> "${draft.frequencyTarget}x/wk"
                                            else -> "daily"
                                        }
                                        val targetLabel = when (draft.type) {
                                            HabitType.DURATION -> "${draft.durationMinutes} min · $schedSuffix"
                                            HabitType.NUMERICAL -> "${draft.targetValue.toInt()} ${draft.unit} · $schedSuffix".trim()
                                            else -> "${draft.category} · $schedSuffix"
                                        }
                                        Text(
                                            text = targetLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = editionStyle.inkSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingHabitId = draft.id
                                            editingText = draft.name
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.a11y_edit_habit_name),
                                            tint = editionStyle.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if ((draft.type == HabitType.DURATION || draft.type == HabitType.NUMERICAL) && isSelected && !isEditing) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(stringResource(R.string.ui_target_2),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = editionStyle.inkSecondary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { onAdjustTarget(draft.id, -1) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(editionStyle.cardAltBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.a11y_decrease_target), tint = editionStyle.inkPrimary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = if (draft.type == HabitType.DURATION) "${draft.durationMinutes} min" else "${draft.targetValue.toInt()} ${draft.unit}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = editionStyle.inkPrimary
                                    )
                                    IconButton(
                                        onClick = { onAdjustTarget(draft.id, 1) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(editionStyle.cardAltBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_increase_target), tint = editionStyle.inkPrimary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            if (isSelected && !isEditing) {
                                val isExpanded = expandedHabitId == draft.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 48.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        `in`.evorez.executing.ui.components.TaskIconTile(
                                            iconKey = draft.iconKey,
                                            category = draft.category,
                                            habitName = draft.name,
                                            colorKey = draft.colorKey,
                                            size = 24.dp
                                        )
                                        Text(
                                            text = when (draft.scheduleType) {
                                                `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS -> "Weekdays"
                                                `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY -> "${draft.frequencyTarget}x/wk"
                                                else -> "Daily"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = editionStyle.inkSecondary
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            expandedHabitId = if (isExpanded) null else draft.id
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 32.dp)
                                    ) {
                                        Text(
                                            text = if (isExpanded) "Hide options" else "Customize",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = editionStyle.accent
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 48.dp, end = 4.dp, top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(
                                                Triple("Daily", `in`.evorez.executing.domain.model.ScheduleType.DAILY, 0b1111111 to 1),
                                                Triple("Weekdays", `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS, 0b0011111 to 1),
                                                Triple("5x/wk", `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY, 0b1111111 to 5),
                                                Triple("3x/wk", `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY, 0b1111111 to 3)
                                            ).forEach { (label, st, maskFreq) ->
                                                val isSchedActive = draft.scheduleType == st &&
                                                    (st != `in`.evorez.executing.domain.model.ScheduleType.WEEKLY_FREQUENCY || draft.frequencyTarget == maskFreq.second) &&
                                                    (st != `in`.evorez.executing.domain.model.ScheduleType.SELECTED_WEEKDAYS || draft.scheduleDaysMask == maskFreq.first)
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (isSchedActive) editionStyle.accentSoft else editionStyle.cardAltBg)
                                                        .border(
                                                            1.dp,
                                                            if (isSchedActive) editionStyle.accent else editionStyle.border,
                                                            RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable {
                                                            onChangeSchedule(draft.id, st, maskFreq.first, maskFreq.second)
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (isSchedActive) editionStyle.accent else editionStyle.inkSecondary
                                                    )
                                                }
                                            }
                                        }

                                        // Icon choices
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf("water", "book", "bolt", "walk", "meditate", "dumbbell", "moon", "focus").forEach { iconOpt ->
                                                val activeIcon = draft.iconKey.equals(iconOpt, ignoreCase = true)
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (activeIcon) editionStyle.accentSoft else editionStyle.cardAltBg)
                                                        .border(
                                                            1.dp,
                                                            if (activeIcon) editionStyle.accent else editionStyle.border,
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable {
                                                            onChangeAppearance(draft.id, iconOpt, draft.colorKey)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    `in`.evorez.executing.ui.components.TaskIconTile(
                                                        iconKey = iconOpt,
                                                        category = draft.category,
                                                        habitName = draft.name,
                                                        colorKey = draft.colorKey,
                                                        size = 22.dp
                                                    )
                                                }
                                            }
                                        }

                                        // Color swatches
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(
                                                "ACCENT" to editionStyle.accent,
                                                "EMERALD" to Color(0xFF10B981),
                                                "SKY" to Color(0xFF0EA5E9),
                                                "AMBER" to Color(0xFFF59E0B),
                                                "VIOLET" to Color(0xFF8B5CF6),
                                                "ROSE" to Color(0xFFF43F5E)
                                            ).forEach { (colorKeyOpt, dotColor) ->
                                                val activeColor = draft.colorKey.equals(colorKeyOpt, ignoreCase = true)
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                        .border(
                                                            width = if (activeColor) 2.dp else 1.dp,
                                                            color = if (activeColor) editionStyle.inkPrimary else Color.Transparent,
                                                            shape = CircleShape
                                                        )
                                                        .clickable {
                                                            onChangeAppearance(draft.id, draft.iconKey, colorKeyOpt)
                                                        }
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

            if (showAddCustom) {
                Surface(
                    shape = RoundedCornerShape(editionStyle.cardRadius),
                    color = editionStyle.cardBg,
                    border = BorderStroke(1.dp, editionStyle.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customHabitName,
                            onValueChange = { customHabitName = it },
                            placeholder = { Text(stringResource(R.string.ui_e_g_morning_mobility)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (customHabitName.trim().isNotEmpty()) {
                                        onAddCustomHabit(customHabitName)
                                        customHabitName = ""
                                        showAddCustom = false
                                    }
                                }
                            ),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onAddCustomHabit(customHabitName)
                                customHabitName = ""
                                showAddCustom = false
                            },
                            enabled = customHabitName.trim().isNotEmpty(),
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = editionStyle.accent, contentColor = editionStyle.onAccent)
                        ) {
                            Text(stringResource(R.string.a11y_add))
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showAddCustom = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    border = BorderStroke(1.dp, editionStyle.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = editionStyle.inkPrimary)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ui_add_custom_habit))
                }
            }

            if (onboardingError != null) {
                Surface(
                    shape = RoundedCornerShape(editionStyle.cardRadius),
                    color = CrimsonDeep.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, CrimsonGlow.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = onboardingError,
                            style = MaterialTheme.typography.bodySmall,
                            color = editionStyle.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_dismiss_error), tint = editionStyle.inkPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onStartExecuting,
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = editionStyle.accent,
                    contentColor = editionStyle.onAccent
                )
            ) {
                Text(
                    text = if (isSubmitting) "Starting…" else "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            TextButton(
                onClick = onStartEmpty,
                enabled = !isSubmitting,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.ui_start_without_adding_habits),
                    style = MaterialTheme.typography.labelLarge,
                    color = editionStyle.inkSecondary
                )
            }
        }
    }
}

@Composable
internal fun OnboardingBackupConfirmDialog(
    preview: BackupPreview,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val dateLabel = remember(preview.exportedAtMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(preview.exportedAtMillis))
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        title = {
            Text(
                text = if (preview.isEncryptedPortable) "Restore Encrypted Backup" else "Restore Backup",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Exported: $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Text(
                    text = "${preview.habitCount} habits · ${preview.taskCount} tasks · ${preview.habitLogCount} logs · ${preview.journalCount} journal entries",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary
                )
                Text(stringResource(R.string.ui_your_restored_settings_and_edition_will_be_preserved_and),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(if (isBusy) "Restoring…" else "Restore & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )
}

internal fun accentPreviewColor(accent: AccentPalette): Color {
    return runCatching { Color(android.graphics.Color.parseColor(accent.hexPreview)) }
        .getOrElse { CrimsonPrimary }
}

internal fun priorityIcon(area: OnboardingPriorityArea): ImageVector = when (area) {
    OnboardingPriorityArea.HEALTH_FITNESS -> Icons.Outlined.FitnessCenter
    OnboardingPriorityArea.FOCUS_PRODUCTIVITY -> Icons.Outlined.CenterFocusStrong
    OnboardingPriorityArea.STUDY_LEARNING -> Icons.Outlined.AutoStories
    OnboardingPriorityArea.DISCIPLINE -> Icons.Outlined.Shield
    OnboardingPriorityArea.SLEEP_RECOVERY -> Icons.Outlined.Bedtime
    OnboardingPriorityArea.CAREER_GROWTH -> Icons.Outlined.TrendingUp
    OnboardingPriorityArea.PERSONAL_DEVELOPMENT -> Icons.Outlined.Bolt
    OnboardingPriorityArea.MENTAL_WELLBEING -> Icons.Outlined.SelfImprovement
}

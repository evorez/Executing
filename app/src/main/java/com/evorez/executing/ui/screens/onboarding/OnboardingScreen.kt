package com.evorez.executing.ui.screens.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.executingWordmark
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme

data class OnboardingHabitPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: String,
    val type: HabitType,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val durationMinutes: Int = 20,
    val iconKey: String = "check",
    val colorKey: String = "ACCENT",
    val badgeColor: Color,
    val badgeInk: Color,
    val isQuitHabit: Boolean = false
)

private val DevelopHabitPresets = listOf(
    OnboardingHabitPreset(
        id = "drink_water",
        name = "Drink Water",
        subtitle = "0/8 cups",
        category = "Fitness & Health",
        type = HabitType.NUMERICAL,
        targetValue = 8.0,
        unit = "cups",
        iconKey = "water",
        colorKey = "LIME",
        badgeColor = Color(0xFFD9F99D),
        badgeInk = Color(0xFF1F2937)
    ),
    OnboardingHabitPreset(
        id = "read_book",
        name = "Read a Book",
        subtitle = "00:00/20:00",
        category = "Mindset & Focus",
        type = HabitType.DURATION,
        targetValue = 20.0,
        unit = "min",
        durationMinutes = 20,
        iconKey = "book",
        colorKey = "AMBER",
        badgeColor = Color(0xFFFDE68A),
        badgeInk = Color(0xFF1F2937)
    ),
    OnboardingHabitPreset(
        id = "brush_floss",
        name = "Brush & Floss",
        subtitle = "Task",
        category = "Discipline & Routines",
        type = HabitType.BOOLEAN,
        iconKey = "health",
        colorKey = "CORAL",
        badgeColor = Color(0xFFFB923C),
        badgeInk = Color(0xFF1F2937)
    ),
    OnboardingHabitPreset(
        id = "morning_workout",
        name = "Train / Workout",
        subtitle = "00:00/30:00",
        category = "Fitness & Health",
        type = HabitType.DURATION,
        targetValue = 30.0,
        unit = "min",
        durationMinutes = 30,
        iconKey = "fitness",
        colorKey = "SKY",
        badgeColor = Color(0xFF7DD3FC),
        badgeInk = Color(0xFF0F172A)
    ),
    OnboardingHabitPreset(
        id = "deep_focus",
        name = "Deep Focus Block",
        subtitle = "00:00/25:00",
        category = "Productivity",
        type = HabitType.DURATION,
        targetValue = 25.0,
        unit = "min",
        durationMinutes = 25,
        iconKey = "focus",
        colorKey = "VIOLET",
        badgeColor = Color(0xFFC4B5FD),
        badgeInk = Color(0xFF1E1B4B)
    ),
    OnboardingHabitPreset(
        id = "connect_people",
        name = "Connect with Family/Friends",
        subtitle = "0/3 people",
        category = "Mindset & Focus",
        type = HabitType.NUMERICAL,
        targetValue = 3.0,
        unit = "people",
        iconKey = "people",
        colorKey = "PINK",
        badgeColor = Color(0xFFF9A8D4),
        badgeInk = Color(0xFF1F2937)
    )
)

private val QuitHabitPresets = listOf(
    OnboardingHabitPreset(
        id = "quit_doomscroll",
        name = "No Doomscrolling",
        subtitle = "Task",
        category = "Mindset & Focus",
        type = HabitType.BOOLEAN,
        iconKey = "focus",
        colorKey = "MINT",
        badgeColor = Color(0xFFBEF264),
        badgeInk = Color(0xFF1A2E05),
        isQuitHabit = true
    ),
    OnboardingHabitPreset(
        id = "quit_sugar",
        name = "Zero Added Sugar",
        subtitle = "Task",
        category = "Fitness & Health",
        type = HabitType.BOOLEAN,
        iconKey = "health",
        colorKey = "INDIGO",
        badgeColor = Color(0xFFA5B4FC),
        badgeInk = Color(0xFF1E1B4B),
        isQuitHabit = true
    ),
    OnboardingHabitPreset(
        id = "quit_late_caffeine",
        name = "No Late Caffeine",
        subtitle = "Task",
        category = "Discipline & Routines",
        type = HabitType.BOOLEAN,
        iconKey = "sleep",
        colorKey = "TEAL",
        badgeColor = Color(0xFF67E8F9),
        badgeInk = Color(0xFF083344),
        isQuitHabit = true
    )
)

@Composable
fun OnboardingScreen(
    currentBase: BaseAppearance,
    currentAccent: AccentPalette,
    onPreviewAppearance: (BaseAppearance, AccentPalette) -> Unit,
    onComplete: (
        appearance: BaseAppearance,
        accent: AccentPalette,
        userName: String,
        selectedHabits: List<OnboardingHabitPreset>,
        enableNotifications: Boolean
    ) -> Unit,
    onSkip: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current

    var step by rememberSaveable { mutableIntStateOf(0) }
    var slideForward by remember { mutableStateOf(true) }

    // Step 0..2 quiz selections
    val selectedFocusAreas = remember { mutableStateListOf<String>() }
    var consistencyAnswer by rememberSaveable { mutableStateOf("") }
    var blockerAnswer by rememberSaveable { mutableStateOf("") }

    // Step 3 habit choices
    val selectedHabitIds = remember {
        mutableStateListOf("drink_water", "read_book", "brush_floss")
    }
    var customHabitDraft by rememberSaveable { mutableStateOf("") }
    val customHabits = remember { mutableStateListOf<OnboardingHabitPreset>() }

    // Step 5 personalization
    var userName by rememberSaveable { mutableStateOf("") }
    var selectedBase by remember { mutableStateOf(currentBase) }
    var selectedAccent by remember { mutableStateOf(currentAccent) }

    val goToStep: (Int) -> Unit = { target ->
        val clamped = target.coerceIn(0, 6)
        slideForward = clamped >= step
        step = clamped
    }

    BackHandler(enabled = step > 0) {
        haptics.buttonPress()
        goToStep(step - 1)
    }

    val finishOnboarding: (Boolean) -> Unit = { enableNotif ->
        val allPresets = DevelopHabitPresets + QuitHabitPresets + customHabits
        val chosen = allPresets.filter { it.id in selectedHabitIds }
        onComplete(
            selectedBase,
            selectedAccent,
            userName.trim(),
            chosen,
            enableNotif
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        finishOnboarding(true)
    }

    // Map 7 steps onto 6 crisp top progress segments (steps 0..5 -> 1..6, step 6 -> 6/6)
    val filledSegments = (step + 1).coerceIn(1, 6)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .executingTopSafePadding()
            .navigationBarsPadding()
    ) {
        // Top Header: Back / Brand + 6-segment Progress Bar + Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0) {
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        goToStep(step - 1)
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(36.dp))
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(6) { idx ->
                    val isFilled = idx < filledSegments
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (isFilled) colors.accent
                                else colors.borderSubtle.copy(alpha = 0.7f)
                            )
                    )
                }
            }

            TextButton(
                onClick = {
                    haptics.buttonPress()
                    onSkip()
                },
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }
        }

        // Animated Step Body
        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val dir = if (slideForward) 1 else -1
                (slideInHorizontally(tween(240)) { it * dir / 3 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(200)) { -it * dir / 3 } + fadeOut(tween(160)))
            },
            label = "onboarding_step_transition"
        ) { currentStep ->
            when (currentStep) {
                0 -> StepFocusAreas(
                    selected = selectedFocusAreas,
                    onToggle = { label ->
                        haptics.buttonPress()
                        if (label in selectedFocusAreas) selectedFocusAreas.remove(label)
                        else selectedFocusAreas.add(label)
                    },
                    onContinue = {
                        haptics.buttonPress()
                        // Smart pre-selection for Step 3 based on Step 0 choices
                        if ("Productivity" in selectedFocusAreas && "deep_focus" !in selectedHabitIds) {
                            selectedHabitIds.add("deep_focus")
                        }
                        if ("Fitness & Health" in selectedFocusAreas && "morning_workout" !in selectedHabitIds) {
                            selectedHabitIds.add("morning_workout")
                        }
                        if ("Quit a Bad Habit" in selectedFocusAreas && "quit_doomscroll" !in selectedHabitIds) {
                            selectedHabitIds.add("quit_doomscroll")
                        }
                        goToStep(1)
                    }
                )

                1 -> StepSingleChoice(
                    title = "How consistent have you been?",
                    options = listOf(
                        "🌱" to "Just starting out",
                        "🔁" to "Tried before, didn't stick",
                        "🎯" to "Pretty consistent already"
                    ),
                    selected = consistencyAnswer,
                    onPick = { picked ->
                        haptics.buttonPress()
                        consistencyAnswer = picked
                        goToStep(2)
                    }
                )

                2 -> StepSingleChoice(
                    title = "What usually stops you?",
                    options = listOf(
                        "😞" to "Motivation fades",
                        "⏳" to "Life gets busy",
                        "👤" to "No accountability",
                        "🤷" to "I simply forget"
                    ),
                    selected = blockerAnswer,
                    onPick = { picked ->
                        haptics.buttonPress()
                        blockerAnswer = picked
                        goToStep(3)
                    }
                )

                3 -> StepChooseHabits(
                    developPresets = DevelopHabitPresets,
                    quitPresets = QuitHabitPresets,
                    customPresets = customHabits,
                    selectedIds = selectedHabitIds,
                    customHabitDraft = customHabitDraft,
                    onCustomDraftChange = { customHabitDraft = it },
                    onAddCustomHabit = {
                        val trimmed = customHabitDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            haptics.buttonPress()
                            val custom = OnboardingHabitPreset(
                                id = "custom_${System.nanoTime()}",
                                name = trimmed,
                                subtitle = "Task",
                                category = "Discipline",
                                type = HabitType.BOOLEAN,
                                badgeColor = colors.accent,
                                badgeInk = colors.onAccent
                            )
                            customHabits.add(custom)
                            selectedHabitIds.add(custom.id)
                            customHabitDraft = ""
                        }
                    },
                    onToggleHabit = { id ->
                        haptics.buttonPress()
                        if (id in selectedHabitIds) selectedHabitIds.remove(id)
                        else selectedHabitIds.add(id)
                    },
                    onContinue = {
                        haptics.buttonPress()
                        goToStep(4)
                    }
                )

                4 -> StepPlanReady(
                    blocker = blockerAnswer,
                    consistency = consistencyAnswer,
                    selectedHabitCount = selectedHabitIds.size,
                    onContinue = {
                        haptics.saveSuccess()
                        goToStep(5)
                    }
                )

                5 -> StepCommunityAndStyle(
                    userName = userName,
                    onUserNameChange = { userName = it },
                    selectedBase = selectedBase,
                    selectedAccent = selectedAccent,
                    onPickAppearance = { base, accent ->
                        haptics.segmentSwitch()
                        selectedBase = base
                        selectedAccent = accent
                        onPreviewAppearance(base, accent)
                    },
                    onContinue = {
                        haptics.buttonPress()
                        goToStep(6)
                    }
                )

                else -> StepStreakReminders(
                    onEnableReminders = {
                        haptics.saveSuccess()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                finishOnboarding(true)
                            } else {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            finishOnboarding(true)
                        }
                    },
                    onNotNow = {
                        haptics.buttonPress()
                        finishOnboarding(false)
                    }
                )
            }
        }
    }
}

@Composable
private fun StepFocusAreas(
    selected: List<String>,
    onToggle: (String) -> Unit,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val options = listOf(
        "💪" to "Fitness & Health",
        "⏰" to "Discipline & Routines",
        "🧠" to "Mindset & Focus",
        "📈" to "Productivity",
        "🚫" to "Quit a Bad Habit"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "What do you want to\nchange?",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 34.sp
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            options.forEach { (emoji, label) ->
                val isSelected = label in selected
                OnboardingOptionCard(
                    emoji = emoji,
                    label = label,
                    selected = isSelected,
                    onClick = { onToggle(label) }
                )
            }
        }

        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = if (selected.isEmpty()) "Continue" else "Continue (${selected.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun StepSingleChoice(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onPick: (String) -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 34.sp
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        options.forEach { (emoji, label) ->
            OnboardingOptionCard(
                emoji = emoji,
                label = label,
                selected = selected == label,
                onClick = { onPick(label) }
            )
        }
    }
}

@Composable
private fun OnboardingOptionCard(
    emoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) colors.accent else colors.borderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = emoji, fontSize = 22.sp)
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepChooseHabits(
    developPresets: List<OnboardingHabitPreset>,
    quitPresets: List<OnboardingHabitPreset>,
    customPresets: List<OnboardingHabitPreset>,
    selectedIds: List<String>,
    customHabitDraft: String,
    onCustomDraftChange: (String) -> Unit,
    onAddCustomHabit: () -> Unit,
    onToggleHabit: (String) -> Unit,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildAnnotatedString {
                    append("Choose your first\n")
                    withStyle(SpanStyle(color = colors.accent)) {
                        append("habits")
                    }
                    append(" to track")
                },
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 34.sp
                ),
                color = colors.textPrimary
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Habits to develop",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )

            (developPresets + customPresets).forEach { preset ->
                OnboardingHabitTile(
                    preset = preset,
                    selected = preset.id in selectedIds,
                    onClick = { onToggleHabit(preset.id) }
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Habits to quit",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "Successful when not reached",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )

            quitPresets.forEach { preset ->
                OnboardingHabitTile(
                    preset = preset,
                    selected = preset.id in selectedIds,
                    onClick = { onToggleHabit(preset.id) }
                )
            }

            // Optional custom habit quick-add
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customHabitDraft,
                    onValueChange = onCustomDraftChange,
                    placeholder = { Text("Add your own habit...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                    colors = executingTextFieldColors()
                )
                Surface(
                    shape = CircleShape,
                    color = colors.accent,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable(onClick = onAddCustomHabit)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add habit",
                            tint = colors.onAccent
                        )
                    }
                }
            }
        }

        Surface(
            color = colors.background,
            border = BorderStroke(0.5.dp, colors.borderSubtle.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "You can edit or add more habits later",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(
                        text = if (selectedIds.isEmpty()) "Continue" else "Continue (${selectedIds.size} selected)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingHabitTile(
    preset: OnboardingHabitPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val tintBg = if (selected) {
        preset.badgeColor.copy(alpha = if (colors.isDark) 0.22f else 0.28f)
    } else {
        colors.surfaceElevated
    }
    val borderColor = if (selected) preset.badgeColor.copy(alpha = 0.85f) else colors.borderSubtle

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(tintBg)
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = borderColor,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(preset.badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = preset.name.firstOrNull()?.uppercase() ?: "H",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = preset.badgeInk
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Box(
            modifier = Modifier
                .padding(end = 6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) preset.badgeColor else Color.Transparent)
                .border(
                    width = if (selected) 0.dp else 1.5.dp,
                    color = if (selected) Color.Transparent else colors.border,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = preset.badgeInk,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun StepPlanReady(
    blocker: String,
    consistency: String,
    selectedHabitCount: Int,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val firstPoint = when (blocker) {
        "Life gets busy" -> "2-second check-ins built for busy days"
        "I simply forget" -> "Smart reminders that keep you on track"
        "No accountability" -> "Clear daily targets & streak protection"
        else -> "Track daily with zero friction"
    }
    val secondPoint = if (consistency == "Pretty consistent already") {
        "Push longer streaks without losing momentum"
    } else {
        "Build streaks you won't want to break"
    }
    val thirdPoint = if (selectedHabitCount > 0) {
        "See your $selectedHabitCount starter habit${if (selectedHabitCount == 1) "" else "s"} compound daily"
    } else {
        "See exactly how consistent you've become"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(28.dp))

            // Glowing circular checkmark
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                colors.accent.copy(alpha = 0.30f),
                                colors.accent.copy(alpha = 0.06f)
                            )
                        )
                    )
                    .border(2.dp, colors.accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Your plan is ready",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))

            PlanBenefitCard(icon = Icons.Outlined.Bolt, text = firstPoint, accent = colors.accent)
            PlanBenefitCard(icon = Icons.Outlined.LocalFireDepartment, text = secondPoint, accent = colors.accent)
            PlanBenefitCard(icon = Icons.Outlined.ShowChart, text = thirdPoint, accent = colors.accent)
        }

        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "This Is My Plan",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun PlanBenefitCard(
    icon: ImageVector,
    text: String,
    accent: Color
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(0.75.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun StepCommunityAndStyle(
    userName: String,
    onUserNameChange: (String) -> Unit,
    selectedBase: BaseAppearance,
    selectedAccent: AccentPalette,
    onPickAppearance: (BaseAppearance, AccentPalette) -> Unit,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(26.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(5) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = "4.8",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary
            )
            Text(
                text = "You're in good company",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = executingWordmark("Join thousands building daily discipline with EXECUTING"),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            // EXECUTING Personalization Card (Name + Surface + Accent)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "MAKE IT YOURS",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    OutlinedTextField(
                        value = userName,
                        onValueChange = onUserNameChange,
                        label = { Text("Your name (optional)") },
                        placeholder = { Text("Shown in your Home greeting") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = executingTextFieldColors()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BaseAppearance.entries.forEach { base ->
                            val active = selectedBase == base
                            val label = when (base) {
                                BaseAppearance.AMOLED -> "AMOLED"
                                BaseAppearance.WHITE -> "Light"
                                BaseAppearance.SYSTEM -> "System"
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPickAppearance(base, selectedAccent) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) colors.accent.copy(alpha = 0.16f) else colors.surfaceMuted,
                                border = BorderStroke(
                                    width = if (active) 1.2.dp else 0.75.dp,
                                    color = if (active) colors.accent else colors.borderSubtle
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) colors.accent else colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccentPalette.entries.forEach { accent ->
                            val swatch = Color(android.graphics.Color.parseColor(accent.hexPreview))
                            val active = selectedAccent == accent
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (active) 2.dp else 0.75.dp,
                                        color = if (active) colors.textPrimary else colors.border,
                                        shape = CircleShape
                                    )
                                    .clickable { onPickAppearance(selectedBase, accent) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = accent.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun StepStreakReminders(
    onEnableReminders: () -> Unit,
    onNotNow: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(26.dp))

            // Glowing Bell Hero
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFFF59E0B).copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(48.dp)
                )
            }

            // Realistic EXECUTING Notification Preview Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent.copy(alpha = 0.18f))
                            .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "E",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = executingWordmark("EXECUTING"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "Your 12-day streak ends tonight. 5 minutes is all it takes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Never lose your streak to a\nforgotten day",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 32.sp
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "We'll only nudge you when it matters. No spam.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onEnableReminders,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Enable Streak Reminders",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            TextButton(onClick = onNotNow) {
                Text(
                    text = "Not now",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }
        }
    }
}

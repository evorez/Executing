package com.evorez.executing.ui.screens.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
        name = "Hydration Target",
        subtitle = "8 cups daily",
        category = "Fitness & Health",
        type = HabitType.NUMERICAL,
        targetValue = 8.0,
        unit = "cups",
        iconKey = "water",
        colorKey = "SKY",
        badgeColor = Color(0xFF38BDF8),
        badgeInk = Color(0xFF082F49)
    ),
    OnboardingHabitPreset(
        id = "read_book",
        name = "Focused Reading",
        subtitle = "20 min",
        category = "Mindset & Focus",
        type = HabitType.DURATION,
        targetValue = 20.0,
        unit = "min",
        durationMinutes = 20,
        iconKey = "book",
        colorKey = "AMBER",
        badgeColor = Color(0xFFFBBF24),
        badgeInk = Color(0xFF451A03)
    ),
    OnboardingHabitPreset(
        id = "morning_routine",
        name = "Morning Reset",
        subtitle = "Daily check",
        category = "Discipline & Routines",
        type = HabitType.BOOLEAN,
        iconKey = "bolt",
        colorKey = "EMERALD",
        badgeColor = Color(0xFF34D399),
        badgeInk = Color(0xFF022C22)
    ),
    OnboardingHabitPreset(
        id = "morning_workout",
        name = "Strength / Movement",
        subtitle = "30 min",
        category = "Fitness & Health",
        type = HabitType.DURATION,
        targetValue = 30.0,
        unit = "min",
        durationMinutes = 30,
        iconKey = "fitness",
        colorKey = "CORAL",
        badgeColor = Color(0xFFFB7185),
        badgeInk = Color(0xFF4C0519)
    ),
    OnboardingHabitPreset(
        id = "deep_focus",
        name = "Deep Work Block",
        subtitle = "25 min",
        category = "Productivity",
        type = HabitType.DURATION,
        targetValue = 25.0,
        unit = "min",
        durationMinutes = 25,
        iconKey = "focus",
        colorKey = "VIOLET",
        badgeColor = Color(0xFFA78BFA),
        badgeInk = Color(0xFF2E1065)
    ),
    OnboardingHabitPreset(
        id = "connect_people",
        name = "Evening Wind-Down",
        subtitle = "Daily check",
        category = "Mindset & Focus",
        type = HabitType.BOOLEAN,
        iconKey = "sleep",
        colorKey = "INDIGO",
        badgeColor = Color(0xFF818CF8),
        badgeInk = Color(0xFF1E1B4B)
    )
)

private val QuitHabitPresets = listOf(
    OnboardingHabitPreset(
        id = "quit_doomscroll",
        name = "Zero Morning Scrolling",
        subtitle = "Avoid",
        category = "Mindset & Focus",
        type = HabitType.BOOLEAN,
        iconKey = "block",
        colorKey = "MINT",
        badgeColor = Color(0xFF4ADE80),
        badgeInk = Color(0xFF052E16),
        isQuitHabit = true
    ),
    OnboardingHabitPreset(
        id = "quit_sugar",
        name = "No Added Sugar",
        subtitle = "Avoid",
        category = "Fitness & Health",
        type = HabitType.BOOLEAN,
        iconKey = "health",
        colorKey = "TEAL",
        badgeColor = Color(0xFF2DD4BF),
        badgeInk = Color(0xFF042F2E),
        isQuitHabit = true
    ),
    OnboardingHabitPreset(
        id = "quit_late_caffeine",
        name = "No Late Caffeine",
        subtitle = "Avoid",
        category = "Discipline & Routines",
        type = HabitType.BOOLEAN,
        iconKey = "sleep",
        colorKey = "AMBER",
        badgeColor = Color(0xFFF59E0B),
        badgeInk = Color(0xFF451A03),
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

    // Step 0: Theme & Identity FIRST
    var userName by rememberSaveable { mutableStateOf("") }
    var selectedBase by remember { mutableStateOf(currentBase) }
    var selectedAccent by remember { mutableStateOf(currentAccent) }

    // Steps 1..3: Calibration
    val selectedFocusAreas = remember { mutableStateListOf<String>() }
    var consistencyAnswer by rememberSaveable { mutableStateOf("") }
    var blockerAnswer by rememberSaveable { mutableStateOf("") }

    // Step 4: Starter Stack
    val selectedHabitIds = remember {
        mutableStateListOf("drink_water", "read_book", "morning_routine")
    }
    var customHabitDraft by rememberSaveable { mutableStateOf("") }
    val customHabits = remember { mutableStateListOf<OnboardingHabitPreset>() }

    val totalSteps = 7
    val goToStep: (Int) -> Unit = { target ->
        val clamped = target.coerceIn(0, totalSteps - 1)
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

    val progressFraction by animateFloatAsState(
        targetValue = (step + 1) / totalSteps.toFloat(),
        animationSpec = tween(260),
        label = "onboarding_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .executingTopSafePadding()
            .navigationBarsPadding()
    ) {
        // Distinct EXECUTING Top Chrome: Back + Wordmark/Step Counter + Continuous Accent Bar + Skip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(0.75.dp, colors.borderSubtle),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable {
                                haptics.buttonPress()
                                goToStep(step - 1)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent.copy(alpha = 0.14f))
                            .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "E",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = colors.accent
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = executingWordmark("EXECUTING"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        ),
                        color = colors.textSecondary
                    )
                    Text(
                        text = "Step ${step + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }

                TextButton(
                    onClick = {
                        haptics.buttonPress()
                        onSkip()
                    },
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                }
            }

            // Sleek continuous track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(colors.borderSubtle.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.accent)
                )
            }
        }

        // Animated Step Content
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
                0 -> StepThemeAndIdentityFirst(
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
                        goToStep(1)
                    }
                )

                1 -> StepFocusAreas(
                    selected = selectedFocusAreas,
                    onToggle = { label ->
                        haptics.buttonPress()
                        if (label in selectedFocusAreas) selectedFocusAreas.remove(label)
                        else selectedFocusAreas.add(label)
                    },
                    onContinue = {
                        haptics.buttonPress()
                        if ("Productivity" in selectedFocusAreas && "deep_focus" !in selectedHabitIds) {
                            selectedHabitIds.add("deep_focus")
                        }
                        if ("Fitness & Health" in selectedFocusAreas && "morning_workout" !in selectedHabitIds) {
                            selectedHabitIds.add("morning_workout")
                        }
                        if ("Quit a Bad Habit" in selectedFocusAreas && "quit_doomscroll" !in selectedHabitIds) {
                            selectedHabitIds.add("quit_doomscroll")
                        }
                        goToStep(2)
                    }
                )

                2 -> StepSingleChoice(
                    eyebrow = "ROUTINE CALIBRATION",
                    title = "How steady has your daily routine been?",
                    options = listOf(
                        CalibrationOption(
                            title = "Starting from zero",
                            subtitle = "Looking for a simple daily reset",
                            icon = Icons.Outlined.AutoAwesome
                        ),
                        CalibrationOption(
                            title = "Restarting momentum",
                            subtitle = "Tried systems before, ready for one that sticks",
                            icon = Icons.Outlined.Repeat
                        ),
                        CalibrationOption(
                            title = "Already consistent",
                            subtitle = "Want tighter tracking, analytics & focus blocks",
                            icon = Icons.Outlined.ShowChart
                        )
                    ),
                    selected = consistencyAnswer,
                    onPick = { picked ->
                        haptics.buttonPress()
                        consistencyAnswer = picked
                        goToStep(3)
                    }
                )

                3 -> StepSingleChoice(
                    eyebrow = "FRICTION CHECK",
                    title = "What usually breaks your streak?",
                    options = listOf(
                        CalibrationOption(
                            title = "Energy drops mid-week",
                            subtitle = "EXECUTING fix: lightweight 2-second check-ins",
                            icon = Icons.Outlined.Bolt
                        ),
                        CalibrationOption(
                            title = "Schedule gets packed",
                            subtitle = "EXECUTING fix: clear focus blocks & daily priorities",
                            icon = Icons.Outlined.Schedule
                        ),
                        CalibrationOption(
                            title = "No clear scorecard",
                            subtitle = "EXECUTING fix: live daily execution % & streak heatmaps",
                            icon = Icons.Outlined.ShowChart
                        ),
                        CalibrationOption(
                            title = "Simply forget in the rush",
                            subtitle = "EXECUTING fix: custom chime & streak-guard alerts",
                            icon = Icons.Outlined.NotificationsActive
                        )
                    ),
                    selected = blockerAnswer,
                    onPick = { picked ->
                        haptics.buttonPress()
                        blockerAnswer = picked
                        goToStep(4)
                    }
                )

                4 -> StepChooseHabits(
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
                                subtitle = "Daily check",
                                category = "Discipline",
                                type = HabitType.BOOLEAN,
                                iconKey = "bolt",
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
                        goToStep(5)
                    }
                )

                5 -> StepPlanReady(
                    userName = userName,
                    selectedBase = selectedBase,
                    blocker = blockerAnswer,
                    consistency = consistencyAnswer,
                    selectedHabitCount = selectedHabitIds.size,
                    onContinue = {
                        haptics.saveSuccess()
                        goToStep(6)
                    }
                )

                else -> StepTrustAndReminders(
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
private fun StepThemeAndIdentityFirst(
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            // Original EXECUTING Architectural Hero Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.accent.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = executingWordmark("WELCOME TO EXECUTING"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            ),
                            color = colors.accent
                        )
                        Text(
                            text = "Set your workspace look first.",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 30.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Your daily system for clarity, streaks, and deep work.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Theme Picker: Dark / System / Light (First step as requested)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "THEME MODE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    ),
                    color = colors.textTertiary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeModePreviewCard(
                        title = "Dark",
                        subtitle = "AMOLED",
                        icon = Icons.Outlined.DarkMode,
                        previewBg = Color(0xFF0A0A0D),
                        previewCard = Color(0xFF17171C),
                        previewInk = Color.White,
                        selected = selectedBase == BaseAppearance.AMOLED,
                        accent = colors.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onPickAppearance(BaseAppearance.AMOLED, selectedAccent) }
                    )
                    ThemeModePreviewCard(
                        title = "System",
                        subtitle = "Auto",
                        icon = Icons.Outlined.Tune,
                        previewBg = Color(0xFF1F2430),
                        previewCard = Color(0xFFE5E7EB),
                        previewInk = Color(0xFF111827),
                        selected = selectedBase == BaseAppearance.SYSTEM,
                        accent = colors.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onPickAppearance(BaseAppearance.SYSTEM, selectedAccent) }
                    )
                    ThemeModePreviewCard(
                        title = "Light",
                        subtitle = "Paper",
                        icon = Icons.Outlined.LightMode,
                        previewBg = Color(0xFFF6F7F9),
                        previewCard = Color(0xFFFFFFFF),
                        previewInk = Color(0xFF111827),
                        selected = selectedBase == BaseAppearance.WHITE,
                        accent = colors.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onPickAppearance(BaseAppearance.WHITE, selectedAccent) }
                    )
                }
            }

            // Accent Color Selector
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ACCENT TONE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            ),
                            color = colors.textTertiary
                        )
                        Text(
                            text = selectedAccent.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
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
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(swatch)
                                    .border(
                                        width = if (active) 2.dp else 0.75.dp,
                                        color = if (active) colors.textPrimary else colors.border,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onPickAppearance(selectedBase, accent) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = accent.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional Name Input
            OutlinedTextField(
                value = userName,
                onValueChange = onUserNameChange,
                label = { Text("Your name (optional)") },
                placeholder = { Text("Shown on your Home header") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = executingTextFieldColors()
            )
        }

        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ThemeModePreviewCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    previewBg: Color,
    previewCard: Color,
    previewInk: Color,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.accent.copy(alpha = 0.12f) else colors.surfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) accent else colors.borderSubtle
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mini UI surface thumbnail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(previewBg)
                    .border(0.5.dp, colors.borderSubtle, RoundedCornerShape(9.dp))
                    .padding(6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(previewCard)
                        )
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(previewInk.copy(alpha = 0.14f))
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) colors.accent else colors.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private data class CalibrationOption(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
private fun StepFocusAreas(
    selected: List<String>,
    onToggle: (String) -> Unit,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val options = listOf(
        CalibrationOption("Fitness & Health", "Workouts, hydration, sleep & recovery", Icons.Outlined.FitnessCenter),
        CalibrationOption("Discipline & Routines", "Morning anchors & daily consistency", Icons.Outlined.Bolt),
        CalibrationOption("Mindset & Focus", "Reading, mindfulness & mental clarity", Icons.Outlined.SelfImprovement),
        CalibrationOption("Productivity", "Deep work blocks & priority execution", Icons.Outlined.WorkOutline),
        CalibrationOption("Quit a Bad Habit", "Break loops like scrolling or late caffeine", Icons.Outlined.Block)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "FOCUS PILLARS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = colors.accent
            )
            Text(
                text = "Where do you want momentum first?",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp
                ),
                color = colors.textPrimary
            )
            Text(
                text = "Select one or more areas to tailor your starter stack.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(4.dp))

            options.forEach { option ->
                ArchitecturalOptionCard(
                    icon = option.icon,
                    title = option.title,
                    subtitle = option.subtitle,
                    selected = option.title in selected,
                    onClick = { onToggle(option.title) }
                )
            }
        }

        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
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
    eyebrow: String,
    title: String,
    options: List<CalibrationOption>,
    selected: String,
    onPick: (String) -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            ),
            color = colors.accent
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 30.sp
            ),
            color = colors.textPrimary
        )
        Spacer(Modifier.height(4.dp))

        options.forEach { option ->
            ArchitecturalOptionCard(
                icon = option.icon,
                title = option.title,
                subtitle = option.subtitle,
                selected = selected == option.title,
                onClick = { onPick(option.title) }
            )
        }
    }
}

@Composable
private fun ArchitecturalOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.accent.copy(alpha = 0.12f) else colors.surfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) colors.accent else colors.borderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (selected) colors.accent.copy(alpha = 0.2f) else colors.surfaceMuted
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) colors.accent else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.25.dp,
                        color = if (selected) Color.Transparent else colors.border,
                        shape = RoundedCornerShape(7.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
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
                text = "STARTER STACK",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = colors.accent
            )
            Text(
                text = "Pick your initial daily habits",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp
                ),
                color = colors.textPrimary
            )
            Text(
                text = "Start lean—you can add, edit, or schedule anything anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = "BUILD DAILY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = colors.textTertiary
            )

            (developPresets + customPresets).forEach { preset ->
                ExecutingHabitStackRow(
                    preset = preset,
                    selected = preset.id in selectedIds,
                    onClick = { onToggleHabit(preset.id) }
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CUT OUT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = colors.textTertiary
                )
                Text(
                    text = "Win by staying clear",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            quitPresets.forEach { preset ->
                ExecutingHabitStackRow(
                    preset = preset,
                    selected = preset.id in selectedIds,
                    onClick = { onToggleHabit(preset.id) }
                )
            }

            // Custom habit quick-add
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
                    placeholder = { Text("Add a custom habit...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                    colors = executingTextFieldColors()
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accent,
                    modifier = Modifier
                        .size(50.dp)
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
            border = BorderStroke(0.5.dp, colors.borderSubtle.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedIds.size} selected",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Editable anytime",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(
                        text = "Continue",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExecutingHabitStackRow(
    preset: OnboardingHabitPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val icon = onboardingPresetIcon(preset.iconKey)
    val rowBg = if (selected) {
        colors.surfaceElevated
    } else {
        colors.surfaceMuted.copy(alpha = 0.65f)
    }
    val borderColor = if (selected) preset.badgeColor.copy(alpha = 0.8f) else colors.borderSubtle

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = rowBg,
        border = BorderStroke(if (selected) 1.4.dp else 0.75.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left vertical accent indicator
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (selected) preset.badgeColor else colors.borderSubtle)
            )

            // Vector icon tile (no copied single-letter circles)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(preset.badgeColor.copy(alpha = if (colors.isDark) 0.18f else 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (colors.isDark) preset.badgeColor else preset.badgeInk,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Target chip
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceMuted,
                border = BorderStroke(0.5.dp, colors.borderSubtle)
            ) {
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Rounded-square checkmark toggle
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) preset.badgeColor else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.25.dp,
                        color = if (selected) Color.Transparent else colors.border,
                        shape = RoundedCornerShape(7.dp)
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
}

private fun onboardingPresetIcon(key: String): ImageVector = when (key.lowercase()) {
    "water" -> Icons.Outlined.WaterDrop
    "book" -> Icons.Outlined.AutoStories
    "fitness" -> Icons.Outlined.FitnessCenter
    "focus" -> Icons.Outlined.Timer
    "sleep" -> Icons.Outlined.Nightlight
    "block" -> Icons.Outlined.Block
    "bolt" -> Icons.Outlined.Bolt
    "health" -> Icons.Outlined.SelfImprovement
    else -> Icons.Outlined.CheckCircle
}

@Composable
private fun StepPlanReady(
    userName: String,
    selectedBase: BaseAppearance,
    blocker: String,
    consistency: String,
    selectedHabitCount: Int,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val firstPoint = when {
        blocker.contains("Schedule", ignoreCase = true) -> "2-second logging built for packed schedules"
        blocker.contains("forget", ignoreCase = true) -> "Custom reminder chimes keep daily cues crisp"
        blocker.contains("scorecard", ignoreCase = true) -> "Live daily execution score & streak heatmaps"
        else -> "Friction-free tracking built for daily momentum"
    }
    val secondPoint = if (consistency.contains("Already", ignoreCase = true)) {
        "Deep focus timer & time-blocked routines unlocked"
    } else {
        "Visual streak protection that rewards showing up"
    }
    val thirdPoint = if (selectedHabitCount > 0) {
        "$selectedHabitCount starter habit${if (selectedHabitCount == 1) "" else "s"} queued in your stack"
    } else {
        "Clean blank workspace ready for your first habit"
    }

    val themeLabel = when (selectedBase) {
        BaseAppearance.AMOLED -> "AMOLED Dark"
        BaseAppearance.WHITE -> "Paper Light"
        BaseAppearance.SYSTEM -> "System Auto"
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Blueprint Summary Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (userName.isNotBlank()) "${userName.trim()}'s Blueprint" else "Your Execution Blueprint",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "$themeLabel · $selectedHabitCount starter habit${if (selectedHabitCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                    }
                }
            }

            PlanBenefitCard(icon = Icons.Outlined.Bolt, text = firstPoint, accent = colors.accent)
            PlanBenefitCard(icon = Icons.Outlined.LocalFireDepartment, text = secondPoint, accent = colors.accent)
            PlanBenefitCard(icon = Icons.Outlined.ShowChart, text = thirdPoint, accent = colors.accent)
        }

        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Lock In Blueprint",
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
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(0.75.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun StepTrustAndReminders(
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // 4.7 Rating + Original EXECUTING Tagline Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(5) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "4.7",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary
                        )
                    }
                    Text(
                        text = "Precision habit execution",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = executingWordmark("Built for people who measure their days by what gets done."),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            // Streak Guard Notification Section
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.accent.copy(alpha = 0.14f))
                    .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = "Protect your daily streak",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Allow gentle reminder chimes so busy evenings never break your streak.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            // Realistic EXECUTING Notification Preview Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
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
                            text = executingWordmark("EXECUTING · STREAK GUARD"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                        Text(
                            text = "2 habits left today—5 minutes keeps your streak alive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onEnableReminders,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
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
                    text = "Enter without reminders",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }
        }
    }
}

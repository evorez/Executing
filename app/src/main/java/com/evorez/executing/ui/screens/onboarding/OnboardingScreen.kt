package com.evorez.executing.ui.screens.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.executingWordmark
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
        subtitle = "Daily",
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
        subtitle = "Daily",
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
    val scope = rememberCoroutineScope()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var slideForward by remember { mutableStateOf(true) }
    var completionTriggered by remember { mutableStateOf(false) }

    // Step 0: Theme & Identity FIRST
    var userName by rememberSaveable { mutableStateOf("") }
    var selectedBase by remember { mutableStateOf(currentBase) }
    var selectedAccent by remember { mutableStateOf(currentAccent) }

    // Steps 1..3: Minimal Calibration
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
        if (!completionTriggered) {
            completionTriggered = true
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
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            withFrameNanos { }
            finishOnboarding(granted)
        }
    }

    val progressFraction by animateFloatAsState(
        targetValue = (step + 1) / totalSteps.toFloat(),
        animationSpec = tween(280),
        label = "onboarding_progress"
    )

    val softViolet = if (colors.isDark) Color(0xFF7B61FF) else Color(0xFF8B5CF6)
    val softRose = if (colors.isDark) Color(0xFFFF7A59) else Color(0xFFFF9A7B)
    val reduceMotion = ExecutingTheme.reduceMotion
    val ambientTransition = rememberInfiniteTransition(label = "onboarding_soft_ambient")
    val ambientDrift by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_drift"
    )
    val drift = if (reduceMotion) 0.5f else ambientDrift

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Soft breathing ambient horizon glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = if (colors.isDark) 0.11f else 0.08f), Color.Transparent),
                    center = Offset(size.width * (0.78f + drift * 0.08f), size.height * (0.08f + drift * 0.03f)),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * (0.78f + drift * 0.08f), size.height * (0.08f + drift * 0.03f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(softViolet.copy(alpha = if (colors.isDark) 0.09f else 0.07f), Color.Transparent),
                    center = Offset(size.width * (0.14f + (1f - drift) * 0.06f), size.height * 0.86f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * (0.14f + (1f - drift) * 0.06f), size.height * 0.86f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(softRose.copy(alpha = if (colors.isDark) 0.06f else 0.05f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * (0.72f - drift * 0.04f)),
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = Offset(size.width * 0.88f, size.height * (0.72f - drift * 0.04f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .executingTopSafePadding()
                .navigationBarsPadding()
        ) {
            // Soft Minimal Top Chrome
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceElevated.copy(alpha = 0.75f),
                            border = BorderStroke(0.6.dp, colors.borderSubtle.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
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
                        Surface(
                            shape = CircleShape,
                            color = colors.accent.copy(alpha = 0.11f),
                            border = BorderStroke(0.8.dp, colors.accent.copy(alpha = 0.25f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "E",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = colors.accent
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Text(
                        text = executingWordmark("EXECUTING"),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.8.sp
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accent.copy(alpha = 0.10f),
                        border = BorderStroke(0.5.dp, colors.accent.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = "${step + 1} / $totalSteps",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceElevated.copy(alpha = 0.72f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.75f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.buttonPress()
                                if (!completionTriggered) {
                                    completionTriggered = true
                                    onSkip()
                                }
                            }
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }

                // Soft pill progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.borderSubtle.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(colors.accent.copy(alpha = 0.9f), softViolet)))
                    )
                }

                // Calm Habit-Rhythm Animated Strip (flows from Start Page -> Homepage)
                OnboardingHabitFlowStrip(
                    accent = colors.accent,
                    softViolet = softViolet,
                    reduceMotion = reduceMotion
                )
            }

            // Animated Step Content
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (slideForward) 1 else -1
                    (slideInHorizontally(tween(240)) { it * dir / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it * dir / 4 } + fadeOut(tween(160)))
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
                        title = "How steady is your routine?",
                        options = listOf(
                            CalibrationOption("Starting fresh", "", Icons.Outlined.AutoAwesome),
                            CalibrationOption("Rebuilding momentum", "", Icons.Outlined.Repeat),
                            CalibrationOption("Already consistent", "", Icons.Outlined.ShowChart)
                        ),
                        selected = consistencyAnswer,
                        onPick = { picked ->
                            haptics.buttonPress()
                            consistencyAnswer = picked
                            goToStep(3)
                        }
                    )

                    3 -> StepSingleChoice(
                        title = "What breaks your flow?",
                        options = listOf(
                            CalibrationOption("Low energy mid-week", "", Icons.Outlined.Bolt),
                            CalibrationOption("Busy schedule", "", Icons.Outlined.Schedule),
                            CalibrationOption("Losing sight of progress", "", Icons.Outlined.ShowChart),
                            CalibrationOption("Forgetting in the rush", "", Icons.Outlined.NotificationsActive)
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
                                    subtitle = "Daily",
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
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationChannels.hasPostNotificationsPermission(context)
                            ) {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                val launched = runCatching {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    true
                                }.getOrDefault(false)
                                if (!launched) {
                                    finishOnboarding(false)
                                }
                            } else {
                                finishOnboarding(NotificationChannels.hasNotificationPermission(context))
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
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            Text(
                text = "Make it yours.",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = colors.textPrimary
            )

            // Theme Picker: Dark / System / Light (First step)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeModePillCard(
                    title = "Dark",
                    icon = Icons.Outlined.DarkMode,
                    previewBg = Color(0xFF0A0A0D),
                    previewCard = Color(0xFF1A1A22),
                    selected = selectedBase == BaseAppearance.AMOLED,
                    accent = colors.accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onPickAppearance(BaseAppearance.AMOLED, selectedAccent) }
                )
                ThemeModePillCard(
                    title = "System",
                    icon = Icons.Outlined.Tune,
                    previewBg = Color(0xFF232836),
                    previewCard = Color(0xFFE5E7EB),
                    selected = selectedBase == BaseAppearance.SYSTEM,
                    accent = colors.accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onPickAppearance(BaseAppearance.SYSTEM, selectedAccent) }
                )
                ThemeModePillCard(
                    title = "Light",
                    icon = Icons.Outlined.LightMode,
                    previewBg = Color(0xFFF8F6FC),
                    previewCard = Color(0xFFFFFFFF),
                    selected = selectedBase == BaseAppearance.WHITE,
                    accent = colors.accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onPickAppearance(BaseAppearance.WHITE, selectedAccent) }
                )
            }

            // Soft Lumina Pill Accent Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = colors.surfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Accent Tone",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = selectedAccent.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentPalette.entries.chunked(5).forEach { rowAccents ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowAccents.forEach { accent ->
                                    val swatch = Color(android.graphics.Color.parseColor(accent.hexPreview))
                                    val active = selectedAccent == accent
                                    val checkTint = com.evorez.executing.ui.theme.resolveAccentOnColor(swatch)
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (active) 2.5.dp else 0.75.dp,
                                                color = if (active) colors.textPrimary else swatch.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable { onPickAppearance(selectedBase, accent) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = accent.label,
                                                tint = checkTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pill-shaped Name Input
            OutlinedTextField(
                value = userName,
                onValueChange = onUserNameChange,
                label = { Text("Your name (optional)") },
                placeholder = { Text("Shown on your Home greeting") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = executingTextFieldColors()
            )
        }

        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(999.dp),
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
private fun ThemeModePillCard(
    title: String,
    icon: ImageVector,
    previewBg: Color,
    previewCard: Color,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val cardScale by animateFloatAsState(
        targetValue = if (selected) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "theme_pill_scale"
    )
    val bgCol by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.09f) else colors.surfaceElevated.copy(alpha = 0.75f),
        animationSpec = tween(220),
        label = "theme_pill_bg"
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.55f) else colors.borderSubtle.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "theme_pill_border"
    )
    Surface(
        modifier = modifier
            .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = bgCol,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.65.dp,
            color = borderCol
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(previewBg)
                    .border(0.5.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(7.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(previewCard)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) colors.accent else colors.textPrimary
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
        CalibrationOption("Fitness & Health", "", Icons.Outlined.FitnessCenter),
        CalibrationOption("Discipline & Routines", "", Icons.Outlined.Bolt),
        CalibrationOption("Mindset & Focus", "", Icons.Outlined.SelfImprovement),
        CalibrationOption("Productivity", "", Icons.Outlined.WorkOutline),
        CalibrationOption("Quit a Bad Habit", "", Icons.Outlined.Block)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "What matters most?",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp
                ),
                color = colors.textPrimary
            )
            Spacer(Modifier.height(4.dp))

            options.forEach { option ->
                LuminaPillOptionCard(
                    icon = option.icon,
                    title = option.title,
                    selected = option.title in selected,
                    onClick = { onToggle(option.title) }
                )
            }
        }

        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(999.dp),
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
    options: List<CalibrationOption>,
    selected: String,
    onPick: (String) -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(4.dp))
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
            LuminaPillOptionCard(
                icon = option.icon,
                title = option.title,
                selected = selected == option.title,
                onClick = { onPick(option.title) }
            )
        }
    }
}

@Composable
private fun LuminaPillOptionCard(
    icon: ImageVector,
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val cardScale by animateFloatAsState(
        targetValue = if (selected) 1.012f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "pill_scale"
    )
    val cardBg by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.11f) else colors.surfaceElevated.copy(alpha = 0.72f),
        animationSpec = tween(220),
        label = "pill_bg"
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.34f) else Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.75f),
        animationSpec = tween(220),
        label = "pill_border"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.55.dp,
            color = borderCol
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent.copy(alpha = 0.16f) else colors.surfaceMuted.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.dp,
                        color = if (selected) Color.Transparent else colors.border.copy(alpha = 0.55f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(13.dp)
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
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pick daily habits",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp
                ),
                color = colors.textPrimary
            )

            Spacer(Modifier.height(4.dp))
            (developPresets + customPresets).forEach { preset ->
                LuminaHabitPillRow(
                    preset = preset,
                    selected = preset.id in selectedIds,
                    onClick = { onToggleHabit(preset.id) }
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Avoid & Reset",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 6.dp)
            )
            quitPresets.forEach { preset ->
                LuminaHabitPillRow(
                    preset = preset,
                    selected = preset.id in selectedIds,
                    onClick = { onToggleHabit(preset.id) }
                )
            }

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
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f),
                    colors = executingTextFieldColors()
                )
                Surface(
                    shape = CircleShape,
                    color = colors.accent,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.surfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Text(
                    text = "${selectedIds.size} selected",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            Button(
                onClick = onContinue,
                modifier = Modifier.height(50.dp),
                shape = RoundedCornerShape(999.dp),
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

@Composable
private fun LuminaHabitPillRow(
    preset: OnboardingHabitPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val icon = onboardingPresetIcon(preset.iconKey)
    val rowBg = if (selected) {
        colors.surfaceElevated.copy(alpha = 0.96f)
    } else {
        colors.surfaceElevated.copy(alpha = 0.62f)
    }
    val borderColor = if (selected) preset.badgeColor.copy(alpha = 0.85f) else colors.borderSubtle

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = rowBg,
        border = BorderStroke(if (selected) 1.4.dp else 0.75.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(preset.badgeColor.copy(alpha = if (colors.isDark) 0.18f else 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (colors.isDark) preset.badgeColor else preset.badgeInk,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) preset.badgeColor else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.25.dp,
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
        blocker.contains("schedule", ignoreCase = true) -> "2-second check-ins built for busy days"
        blocker.contains("forgetting", ignoreCase = true) -> "Calm reminder chimes keep daily cues clear"
        blocker.contains("progress", ignoreCase = true) -> "Live completion rings & streak heatmaps"
        else -> "Clean, friction-free daily tracking"
    }
    val secondPoint = if (consistency.contains("Already", ignoreCase = true)) {
        "Deep focus blocks & daily routines unlocked"
    } else {
        "Visual streak momentum that rewards showing up"
    }
    val thirdPoint = if (selectedHabitCount > 0) {
        "$selectedHabitCount starter habit${if (selectedHabitCount == 1) "" else "s"} ready in your workspace"
    } else {
        "Clean workspace ready for your first habit"
    }

    val themeLabel = when (selectedBase) {
        BaseAppearance.AMOLED -> "Dark"
        BaseAppearance.WHITE -> "Light"
        BaseAppearance.SYSTEM -> "System"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceElevated.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (userName.isNotBlank()) "${userName.trim()}'s Setup" else "Your Setup is Ready",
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

            PlanBenefitPill(icon = Icons.Outlined.Bolt, text = firstPoint, accent = colors.accent)
            PlanBenefitPill(icon = Icons.Outlined.LocalFireDepartment, text = secondPoint, accent = colors.accent)
            PlanBenefitPill(icon = Icons.Outlined.ShowChart, text = thirdPoint, accent = colors.accent)
        }

        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(999.dp),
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
private fun PlanBenefitPill(
    icon: ImageVector,
    text: String,
    accent: Color
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = colors.surfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(0.75.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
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
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // 4.7 Rating Pill Card with clean EXECUTING tagline
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceElevated.copy(alpha = 0.88f),
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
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
                                modifier = Modifier.size(19.dp)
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
                        text = "Built for consistent daily action",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = executingWordmark("Quiet clarity for habits, focus, and daily momentum."),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.14f))
                    .border(1.dp, colors.accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = "Stay on track",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
                color = colors.surfaceElevated.copy(alpha = 0.88f),
                border = BorderStroke(0.75.dp, colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "E",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = executingWordmark("EXECUTING"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                        Text(
                            text = "2 tasks left today—finish strong.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onEnableReminders,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Enable Notifications",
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

@Composable
private fun OnboardingHabitFlowStrip(
    accent: Color,
    softViolet: Color,
    reduceMotion: Boolean
) {
    val colors = ExecutingTheme.colors
    var activeIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        while (true) {
            delay(1300L)
            activeIdx = (activeIdx + 1) % 3
        }
    }
    val pills = listOf(
        "Hydrate" to Icons.Outlined.WaterDrop,
        "Read" to Icons.Outlined.AutoStories,
        "Focus" to Icons.Outlined.Bolt
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        pills.forEachIndexed { idx, (label, icon) ->
            val checked = idx <= activeIdx
            val pillScale by animateFloatAsState(
                targetValue = if (idx == activeIdx && !reduceMotion) 1.03f else 1f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                label = "flow_pill_scale_$idx"
            )
            val pillBg by animateColorAsState(
                targetValue = if (checked) {
                    accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
                } else {
                    colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.58f else 0.78f)
                },
                animationSpec = tween(360, easing = FastOutSlowInEasing),
                label = "flow_pill_bg_$idx"
            )
            val dotBg by animateColorAsState(
                targetValue = if (checked) accent else softViolet.copy(alpha = 0.16f),
                animationSpec = tween(320),
                label = "flow_dot_bg_$idx"
            )
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { scaleX = pillScale; scaleY = pillScale },
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                shadowElevation = if (checked && !colors.isDark) 2.dp else 0.dp,
                border = BorderStroke(
                    width = 0.5.dp,
                    color = if (checked) {
                        Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.85f)
                    } else {
                        Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.65f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(dotBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.Check else icon,
                            contentDescription = null,
                            tint = if (checked) colors.onAccent else softViolet,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (checked) colors.textPrimary else colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

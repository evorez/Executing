package `in`.evorez.executing.ui.screens.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.OnboardingEditionSpec
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.OnboardingPriorityArea
import `in`.evorez.executing.domain.engine.OnboardingStarterDraft
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingBrandRed
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.components.premium.EditionHomePreview
import `in`.evorez.executing.ui.components.premium.EditionPreviewCatalog
import `in`.evorez.executing.ui.components.premium.EditionPreviewData
import `in`.evorez.executing.ui.components.premium.EditionPreviewHabit
import `in`.evorez.executing.ui.components.premium.FullScreenEditionPreview
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

data class OnboardingPersonaGoal(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val packId: String,
    val priorityId: String
)

data class OnboardingDemoSampleHabit(
    val id: String,
    val title: String,
    val meta: String,
    val icon: ImageVector,
    val initialDone: Boolean
)

object OnboardingV2Catalog {
    const val TOTAL_STEPS = 6

    val personaGoals: List<OnboardingPersonaGoal> = listOf(
        OnboardingPersonaGoal(
            id = "study",
            title = "Study",
            icon = Icons.Outlined.AutoStories,
            packId = "student",
            priorityId = OnboardingPriorityArea.STUDY_LEARNING.id
        ),
        OnboardingPersonaGoal(
            id = "fitness",
            title = "Fitness",
            icon = Icons.Outlined.FitnessCenter,
            packId = "fitness",
            priorityId = OnboardingPriorityArea.HEALTH_FITNESS.id
        ),
        OnboardingPersonaGoal(
            id = "productivity",
            title = "Productivity",
            icon = Icons.Outlined.CenterFocusStrong,
            packId = "developer",
            priorityId = OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id
        ),
        OnboardingPersonaGoal(
            id = "creativity",
            title = "Creativity",
            icon = Icons.Outlined.Brush,
            packId = "creator",
            priorityId = OnboardingPriorityArea.CAREER_GROWTH.id
        ),
        OnboardingPersonaGoal(
            id = "personal_growth",
            title = "Personal Growth",
            icon = Icons.Outlined.SelfImprovement,
            packId = "minimalist",
            priorityId = OnboardingPriorityArea.PERSONAL_DEVELOPMENT.id
        ),
        OnboardingPersonaGoal(
            id = "better_routines",
            title = "Better Routines",
            icon = Icons.Outlined.Repeat,
            packId = "minimalist",
            priorityId = OnboardingPriorityArea.DISCIPLINE.id
        )
    )

    val extendedPersonaGoals: List<OnboardingPersonaGoal> = listOf(
        OnboardingPersonaGoal(
            id = "entrepreneur",
            title = "Entrepreneur",
            icon = Icons.Outlined.RocketLaunch,
            packId = "entrepreneur",
            priorityId = OnboardingPriorityArea.CAREER_GROWTH.id
        ),
        OnboardingPersonaGoal(
            id = "professional",
            title = "Professional",
            icon = Icons.Outlined.WorkOutline,
            packId = "professional",
            priorityId = OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id
        ),
        OnboardingPersonaGoal(
            id = "mindfulness",
            title = "Mindfulness",
            icon = Icons.Outlined.SelfImprovement,
            packId = "mindfulness",
            priorityId = OnboardingPriorityArea.MENTAL_WELLBEING.id
        ),
        OnboardingPersonaGoal(
            id = "self_improvement",
            title = "Self-Improvement",
            icon = Icons.Outlined.TrendingUp,
            packId = "self_improvement",
            priorityId = OnboardingPriorityArea.PERSONAL_DEVELOPMENT.id
        )
    )

    val demoSampleHabits: List<OnboardingDemoSampleHabit> = listOf(
        OnboardingDemoSampleHabit("demo_read", "Read for 20 minutes", "20 min · Focus", Icons.Outlined.AutoStories, true),
        OnboardingDemoSampleHabit("demo_water", "Drink water", "8 cups · Health", Icons.Outlined.WaterDrop, false),
        OnboardingDemoSampleHabit("demo_deep", "Deep work", "45 min · Output", Icons.Outlined.CenterFocusStrong, false),
        OnboardingDemoSampleHabit("demo_reflect", "Evening reflection", "Journal · Calm", Icons.Outlined.Bedtime, false)
    )

    fun starterDraftsForSelectedPersonas(selectedGoalIds: Set<String>): List<OnboardingStarterDraft> {
        if (selectedGoalIds.isEmpty()) {
            return OnboardingEngine.recommendationsForPriorities(emptyList())
        }
        val selectedGoals = (personaGoals + extendedPersonaGoals).filter { it.id in selectedGoalIds }
        val packDrafts = selectedGoals.flatMap { goal ->
            OnboardingEngine.starterDraftsForPersonaPack(goal.packId)
        }
        val priorityDrafts = OnboardingEngine.recommendationsForPriorities(
            selectedGoals.map { it.priorityId }.distinct().take(OnboardingEngine.MAX_PRIORITY_SELECTIONS)
        )
        val combined = LinkedHashMap<String, OnboardingStarterDraft>()
        (packDrafts + priorityDrafts).forEach { draft ->
            val norm = draft.name.trim().lowercase()
            if (!combined.containsKey(norm)) {
                combined[norm] = draft
            }
        }
        return combined.values.take(6).toList()
    }
}

/* --- Screen 1: Welcome --- */
@Composable
internal fun OnboardingScreen1WelcomeV2(
    isBackupBusy: Boolean,
    backupError: String?,
    onDismissError: () -> Unit,
    onGetStarted: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    val policy = ExecutingTheme.motionPolicy
    val ringTarget = remember { mutableStateOf(if (policy.isOff) 0.78f else 0f) }
    LaunchedEffect(Unit) { ringTarget.value = 0.78f }
    val ringSweep by animateFloatAsState(
        targetValue = ringTarget.value,
        animationSpec = ExecutingMotionTokens.componentSpec(policy),
        label = "welcomeRingSweep"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                modifier = Modifier.size(132.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 4.dp.toPx()
                    val inset = strokePx + 4.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(ExecutingBrandRed, Color(0xFFFF6B81), ExecutingBrandRed)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * ringSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.executing_logo),
                        contentDescription = "EXECUTING logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = executingWordmark("EXECUTING", redColor = ExecutingBrandRed),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        letterSpacing = 3.2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFE7E8EE)
                )

                Text(
                    text = "Less intention.\nMore execution.",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 42.sp,
                        letterSpacing = (-0.6).sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(top = 24.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (backupError != null) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    color = Color(0xFF4C0D1D).copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ExecutingBrandRed.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = backupError,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss", tint = Color.White)
                        }
                    }
                }
            }

            Button(
                onClick = onGetStarted,
                enabled = !isBackupBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExecutingBrandRed,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Get Started",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            OutlinedButton(
                onClick = onRestoreBackup,
                enabled = !isBackupBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF14151B),
                    contentColor = Color(0xFFE7E8EE)
                )
            ) {
                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBackupBusy) "Reading Backup…" else "Restore Backup",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Text(
                text = "EVOREZ LABS",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White.copy(alpha = 0.42f),
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

/* --- Screen 2: Interactive Product Demonstration (Isolated Sample Data) --- */
@Composable
internal fun OnboardingScreen2DemoV2(
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val haptics = LocalExecutingHaptics.current

    // Strictly isolated local Composable state — never persisted to Room or DataStore
    var completedDemoIds by remember {
        mutableStateOf(
            OnboardingV2Catalog.demoSampleHabits.filter { it.initialDone }.map { it.id }.toSet()
        )
    }
    val totalCount = OnboardingV2Catalog.demoSampleHabits.size
    val doneCount = completedDemoIds.size
    val fraction = doneCount.toFloat() / totalCount.toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = ExecutingMotionTokens.componentSpec(policy),
        label = "demoRing"
    )
    val simulatedScore = 44 + (doneCount * 14)
    val animatedScore by animateIntAsState(
        targetValue = simulatedScore,
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "demoScore"
    )
    val streakDays = if (doneCount == totalCount) 8 else 6 + if (doneCount >= 2) 1 else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Build momentum.",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Tap a habit below to see how your day updates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            // Miniature interactive dashboard card
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.xl),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 6.dp.toPx()
                                val inset = strokePx / 2f + 2.dp.toPx()
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                drawArc(
                                    color = colors.borderSubtle,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = colors.accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedFraction,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "$doneCount/$totalCount",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textPrimary
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Today's Rhythm",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = colors.accentSoft
                                ) {
                                    Text(
                                        text = "Score $animatedScore",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = colors.surfaceRecessed
                                ) {
                                    Text(
                                        text = "${streakDays}d streak",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OnboardingV2Catalog.demoSampleHabits.forEach { item ->
                            val isDone = item.id in completedDemoIds
                            val rowBg by animateColorAsState(
                                targetValue = if (isDone) colors.accentSoft.copy(alpha = 0.55f) else colors.surface,
                                animationSpec = ExecutingMotionTokens.microSpec(policy),
                                label = "demoRowBg"
                            )
                            val rowBorder by animateColorAsState(
                                targetValue = if (isDone) colors.accent else colors.borderSubtle,
                                animationSpec = ExecutingMotionTokens.microSpec(policy),
                                label = "demoRowBorder"
                            )
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.md),
                                color = rowBg,
                                border = BorderStroke(1.dp, rowBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(ExecutingRadii.md))
                                    .semantics {
                                        selected = isDone
                                        contentDescription = "Sample habit ${item.title}"
                                    }
                                    .clickable(role = Role.Checkbox) {
                                        if (isDone) {
                                            haptics.buttonPress()
                                            completedDemoIds = completedDemoIds - item.id
                                        } else {
                                            haptics.habitComplete()
                                            completedDemoIds = completedDemoIds + item.id
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (isDone) colors.accent else colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = item.meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isDone) colors.accent else Color.Transparent)
                                            .border(1.5.dp, if (isDone) colors.accent else colors.border, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isDone) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = colors.onAccent,
                                                modifier = Modifier.size(14.dp)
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 18.dp, bottom = 6.dp)
        ) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

/* --- Screen 3: Personalization (Persona Cards) --- */
@Composable
internal fun OnboardingScreen3PersonalizationV2(
    selectedGoalIds: Set<String>,
    onToggleGoal: (String) -> Unit,
    onContinue: () -> Unit,
    onSkipRecommendations: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var showMorePacks by rememberSaveable {
        mutableStateOf(OnboardingV2Catalog.extendedPersonaGoals.any { it.id in selectedGoalIds })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "What are you working towards?",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Select one or more areas for tailored starter habits.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OnboardingV2Catalog.personaGoals.chunked(2).forEach { pair ->
                    PersonaGoalGridRow(
                        pair = pair,
                        selectedGoalIds = selectedGoalIds,
                        onToggleGoal = onToggleGoal
                    )
                }

                TextButton(
                    onClick = { showMorePacks = !showMorePacks },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(
                        text = if (showMorePacks) "Hide specialized persona packs" else "More persona packs (4)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showMorePacks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showMorePacks) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OnboardingV2Catalog.extendedPersonaGoals.chunked(2).forEach { pair ->
                            PersonaGoalGridRow(
                                pair = pair,
                                selectedGoalIds = selectedGoalIds,
                                onToggleGoal = onToggleGoal
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 18.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = if (selectedGoalIds.isEmpty()) "Continue" else "Build My Starter Plan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            TextButton(
                onClick = onSkipRecommendations,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Skip recommendations", color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun PersonaGoalGridRow(
    pair: List<OnboardingPersonaGoal>,
    selectedGoalIds: Set<String>,
    onToggleGoal: (String) -> Unit
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        pair.forEach { goal ->
            val isSelected = goal.id in selectedGoalIds
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.accentSoft else colors.surfaceElevated,
                animationSpec = ExecutingMotionTokens.microSpec(policy),
                label = "personaBg_${goal.id}"
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.border,
                animationSpec = ExecutingMotionTokens.microSpec(policy),
                label = "personaBorder_${goal.id}"
            )
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.lg),
                color = bg,
                border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 96.dp)
                    .clip(RoundedCornerShape(ExecutingRadii.lg))
                    .semantics {
                        selected = isSelected
                        contentDescription = "${goal.title} focus area"
                    }
                    .clickable(role = Role.Checkbox) { onToggleGoal(goal.id) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = goal.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (pair.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

/* --- Screen 4: Choose Your Style (Interactive Authentic 6-Edition Previews) --- */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingScreen4StyleV2(
    entitlementState: EntitlementState,
    selectedEdition: AppEdition,
    selectedBase: BaseAppearance,
    selectedAccent: AccentPalette,
    onSelectEdition: (AppEdition) -> Unit,
    onSelectBase: (BaseAppearance) -> Unit,
    onSelectAccent: (AccentPalette) -> Unit,
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val editions = remember(entitlementState) { OnboardingEngine.editionCatalog(entitlementState) }
    val initialPage = remember(editions, selectedEdition) {
        editions.indexOfFirst { it.edition == selectedEdition }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { editions.size })
    var fullScreenPreviewEdition by rememberSaveable { mutableStateOf<String?>(null) }

    // Isolated interactive toggle state for the preview dashboard
    val toggledPreviewHabitIds = remember { mutableStateListOf<String>() }

    val isDarkPreview = when (selectedBase) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(pagerState.settledPage) {
        val focusedSpec = editions.getOrNull(pagerState.settledPage)
        if (focusedSpec != null && focusedSpec.isUnlocked && focusedSpec.edition != selectedEdition) {
            onSelectEdition(focusedSpec.edition)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Make it yours.",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "Swipe to explore each interactive dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            contentPadding = PaddingValues(horizontal = 36.dp),
            pageSpacing = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) { pageIndex ->
            val spec = editions[pageIndex]
            val isSelected = spec.edition == selectedEdition
            val pagePolicy = ExecutingTheme.motionPolicy
            val pageOffset = abs((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, 1f)
            val toggledSet = toggledPreviewHabitIds.toSet()
            val previewData = remember(spec.edition, isDarkPreview, toggledSet) {
                EditionPreviewCatalog.sampleData(
                    edition = spec.edition,
                    isDark = isDarkPreview,
                    toggledHabitIds = toggledSet
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        if (!pagePolicy.isOff) {
                            val s = 1f - 0.05f * pageOffset
                            scaleX = s
                            scaleY = s
                            alpha = 1f - 0.22f * pageOffset
                        }
                    }
                    .clip(RoundedCornerShape(ExecutingRadii.xl)),
                shape = RoundedCornerShape(ExecutingRadii.xl),
                color = colors.surfaceElevated,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.accent else colors.border
                )
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(276.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.lg))
                    ) {
                        EditionHomePreview(
                            data = previewData,
                            compactMode = true,
                            interactive = true,
                            forceLightweight = true,
                            showFloatingNavBar = true,
                            onHabitToggle = { habitId ->
                                haptics.buttonPress()
                                if (habitId in toggledPreviewHabitIds) {
                                    toggledPreviewHabitIds.remove(habitId)
                                } else {
                                    toggledPreviewHabitIds.add(habitId)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = {
                                haptics.buttonPress()
                                fullScreenPreviewEdition = spec.edition.name
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fullscreen,
                                contentDescription = "Full-screen ${spec.title} preview",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = spec.isUnlocked) {
                                haptics.segmentSwitch()
                                onSelectEdition(spec.edition)
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = spec.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        when {
                            !spec.isUnlocked -> {
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.textSecondary)
                                        Text("Premium", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                }
                            }
                            isSelected -> {
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = colors.accent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.onAccent)
                                        Text("Selected", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.onAccent)
                                    }
                                }
                            }
                            else -> {
                                Text("Tap to select", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                            }
                        }
                    }
                }
            }
        }

        // Page dots
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            editions.forEachIndexed { idx, spec ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (active) 20.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) colors.accent else colors.border)
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(idx) }
                            if (spec.isUnlocked) onSelectEdition(spec.edition)
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact Light/Dark toggle + Compact accent swatches (no visible color names)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.lg),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(BaseAppearance.WHITE, "Light", Icons.Outlined.LightMode),
                            Triple(BaseAppearance.AMOLED, "Dark", Icons.Outlined.DarkMode)
                        ).forEach { (base, label, icon) ->
                            val picked = if (base == BaseAppearance.WHITE) !isDarkPreview else isDarkPreview
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .clickable { onSelectBase(base) },
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = if (picked) colors.accent else colors.surface,
                                border = BorderStroke(1.dp, if (picked) colors.accent else colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (picked) colors.onAccent else colors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (picked) colors.onAccent else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AccentPalette.entries.forEach { accent ->
                            val picked = selectedAccent == accent
                            val swatchColor = accentPreviewColor(accent)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .semantics {
                                        contentDescription = "Select accent color"
                                        selected = picked
                                    }
                                    .clickable { onSelectAccent(accent) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (picked) 2.5.dp else 1.dp,
                                            color = if (picked) colors.textPrimary else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (picked) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val isSelectedEditionUnlocked = OnboardingEngine.isEditionUnlocked(selectedEdition, entitlementState)
            val selectedTitle = editions.firstOrNull { it.edition == selectedEdition }?.title ?: "Classic"
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = if (isSelectedEditionUnlocked) "Continue with $selectedTitle" else "Continue (Previewing $selectedTitle)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }

    fullScreenPreviewEdition?.let { key ->
        AppEdition.entries.firstOrNull { it.name == key }?.let { edition ->
            FullScreenEditionPreview(
                initialEdition = edition,
                onDismiss = { fullScreenPreviewEdition = null }
            )
        }
    }
}

/* --- Screen 6: Ready --- */
@Composable
internal fun OnboardingScreen6ReadyV2(
    entitlementState: EntitlementState,
    selectedEdition: AppEdition,
    selectedBase: BaseAppearance,
    selectedAccent: AccentPalette,
    chosenHabits: List<OnboardingStarterDraft>,
    isSubmitting: Boolean,
    onboardingError: String?,
    onDismissError: () -> Unit,
    onStartExecuting: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val isEditionUnlocked = OnboardingEngine.isEditionUnlocked(selectedEdition, entitlementState)
    val effectiveEdition = if (isEditionUnlocked) selectedEdition else AppEdition.CLASSIC
    val isDarkPreview = when (selectedBase) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> isSystemInDarkTheme()
    }
    val style = remember(effectiveEdition, isDarkPreview, selectedAccent, colors) {
        onboardingEditionSurfaceStyle(
            edition = effectiveEdition,
            isDark = isDarkPreview,
            accentColor = accentPreviewColor(selectedAccent),
            fallback = colors
        )
    }
    val editionTitle = remember(effectiveEdition) {
        OnboardingEngine.editionCatalog().firstOrNull { it.edition == effectiveEdition }?.title ?: "Classic"
    }
    val selectedTitle = remember(selectedEdition) {
        OnboardingEngine.editionCatalog().firstOrNull { it.edition == selectedEdition }?.title ?: "Classic"
    }
    val previewHabits = remember(chosenHabits) {
        if (chosenHabits.isEmpty()) {
            listOf(
                EditionPreviewHabit(
                    id = "ready_empty",
                    name = "Start fresh on your terms",
                    category = "Habit",
                    detail = "Add habits anytime",
                    completedDetail = "Done",
                    iconKey = "star",
                    completed = false
                )
            )
        } else {
            chosenHabits.take(4).map {
                val meta = if (it.type == HabitType.DURATION) "${it.durationMinutes} min" else it.category
                EditionPreviewHabit(
                    id = "ready_${it.id}",
                    name = it.name,
                    category = it.category,
                    detail = meta,
                    completedDetail = "$meta · Done",
                    iconKey = it.iconKey.ifBlank { "star" },
                    completed = false
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "You're ready.",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = style.inkPrimary
                )
                Text(
                    text = if (isEditionUnlocked) {
                        "$editionTitle · ${if (isDarkPreview) "Dark" else "Light"} · ${chosenHabits.size} ${if (chosenHabits.size == 1) "habit" else "habits"} ready"
                    } else {
                        "Classic (Free) · ${if (isDarkPreview) "Dark" else "Light"} · $selectedTitle Edition is part of Executing Premium"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.inkSecondary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(ExecutingRadii.xl))
                    .border(1.5.dp, style.accent.copy(alpha = 0.55f), RoundedCornerShape(ExecutingRadii.xl))
            ) {
                EditionHomePreview(
                    data = EditionPreviewCatalog.sampleData(
                        edition = effectiveEdition,
                        isDark = isDarkPreview
                    ).copy(
                        executionScore = 0,
                        scoreDeltaLabel = "Fresh start",
                        streakDays = 0,
                        bestStreakDays = 0,
                        completedCount = 0,
                        totalCount = previewHabits.size,
                        focusMinutesToday = 0,
                        habits = previewHabits
                    ),
                    compactMode = true,
                    interactive = false,
                    forceLightweight = true,
                    showFloatingNavBar = true,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AnimatedVisibility(visible = onboardingError != null) {
                onboardingError?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.md),
                        color = style.cardAltBg,
                        border = BorderStroke(1.dp, ExecutingBrandRed)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = style.inkPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = onDismissError, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Close, contentDescription = "Dismiss", tint = style.inkPrimary)
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 20.dp, bottom = 6.dp)
        ) {
            Button(
                onClick = onStartExecuting,
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = style.accent,
                    contentColor = style.onAccent
                )
            ) {
                Text(
                    text = if (isSubmitting) "Preparing Workspace…" else "Start Executing",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

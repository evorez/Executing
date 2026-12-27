@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package `in`.evorez.executing.ui.screens.onboarding

import androidx.compose.ui.res.stringResource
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
import androidx.compose.ui.draw.shadow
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
import `in`.evorez.executing.ui.theme.ExecutingBorders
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

/** Honest one-line description of what a chosen focus area adds to the plan. */
internal fun goalStarterSubtitle(goal: OnboardingPersonaGoal): String =
    when (goal.priorityId) {
        "focus", "deep_work" -> "Deep-work sessions and distraction shielding"
        "health", "fitness" -> "Movement, hydration and sleep anchors"
        "learning", "reading" -> "Daily reading and study blocks"
        "mind", "mindfulness" -> "Morning routine and reflection prompts"
        else -> "Starter habits with daily tracking"
    }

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
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    Box(modifier = Modifier.fillMaxSize()) {
        AiryBackdrop(intensity = 0.85f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Polished floating glass circle with the E✓ mark.
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .shadow(
                            elevation = if (colors.isDark) 10.dp else 16.dp,
                            shape = CircleShape,
                            ambientColor = colors.accent.copy(alpha = 0.20f),
                            spotColor = colors.accent.copy(alpha = 0.26f)
                        )
                        .clip(CircleShape)
                        .background(colors.surface.copy(alpha = if (colors.isDark) 0.72f else 0.92f))
                        .border(ExecutingBorders.hairline, colors.borderSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.executing_logo),
                        contentDescription = stringResource(R.string.a11y_executing_logo_2),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = "Execute Daily.\nZero Distractions.",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp,
                        lineHeight = 42.sp,
                        letterSpacing = (-1.0).sp
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(stringResource(R.string.ui_the_offline_first_habit_tracker_and_deep_focus_engine),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(26.dp))

                // Honest value pillars only — no fabricated user counts, ratings or reviews.
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LaurelValuePill("15+ hours of focus, every week")
                    LaurelValuePill("100% encrypted · local-first")
                    LaurelValuePill("Built for daily discipline")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(top = 26.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (backupError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExecutingRadii.card),
                        color = colors.dangerSoft,
                        border = BorderStroke(ExecutingBorders.hairline, colors.danger.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = backupError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissError) { Text(stringResource(R.string.a11y_dismiss), color = colors.accent) }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PremiumPillButton(
                    text = "Get Started",
                    onClick = {
                        haptics.buttonPress()
                        onGetStarted()
                    },
                    enabled = !isBackupBusy
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(stringResource(R.string.ui_private_google_drive_backup_zero_trackers),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }

                TextButton(onClick = onRestoreBackup, enabled = !isBackupBusy) {
                    Text(
                        text = if (isBackupBusy) "Reading backup…" else "Restore from backup",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
internal fun OnboardingScreen2DemoV2(
    onContinue: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    Box(modifier = Modifier.fillMaxSize()) {
        AiryBackdrop(intensity = 1f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Block Distractions.\nProtect Your Streaks.",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 34.sp,
                        letterSpacing = (-0.6).sp
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))
                PhoneMockupCard(
                    title = "Instagram blocked",
                    subtitle = "0 / 5 opens today",
                    primaryLabel = "Open App",
                    secondaryLabel = "Nevermind"
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(top = 24.dp, bottom = 10.dp)
            ) {
                Text(stringResource(R.string.ui_executing_combines_app_blocking_with_habit_tracking_so_a),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
                PremiumPillButton(
                    text = "Continue",
                    onClick = {
                        haptics.buttonPress()
                        onContinue()
                    }
                )
            }
        }
    }
}

@Composable
internal fun OnboardingScreen3PersonalizationV2(
    selectedGoalIds: Set<String>,
    onToggleGoal: (String) -> Unit,
    onContinue: () -> Unit,
    onSkipRecommendations: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    var showMorePacks by rememberSaveable {
        mutableStateOf(OnboardingV2Catalog.extendedPersonaGoals.any { it.id in selectedGoalIds })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AiryBackdrop(intensity = 0.5f)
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
                StepProgressTrack(step = 1, total = 3)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.ui_what_do_you_want_to_build),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                    Text(stringResource(R.string.ui_pick_the_areas_that_matter_we_turn_them_into_starter_habi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnboardingV2Catalog.personaGoals.forEach { goal ->
                        PremiumSelectionCard(
                            title = goal.title,
                            subtitle = goalStarterSubtitle(goal),
                            icon = goal.icon,
                            selected = goal.id in selectedGoalIds,
                            onClick = {
                                haptics.segmentSwitch()
                                onToggleGoal(goal.id)
                            }
                        )
                    }

                    TextButton(onClick = { showMorePacks = !showMorePacks }) {
                        Text(
                            text = if (showMorePacks) "Fewer options" else "More focus packs",
                            color = colors.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (showMorePacks) {
                        OnboardingV2Catalog.extendedPersonaGoals.forEach { goal ->
                            PremiumSelectionCard(
                                title = goal.title,
                                subtitle = goalStarterSubtitle(goal),
                                icon = goal.icon,
                                selected = goal.id in selectedGoalIds,
                                onClick = {
                                    haptics.segmentSwitch()
                                    onToggleGoal(goal.id)
                                }
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(top = 20.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PremiumPillButton(
                    text = "Continue",
                    onClick = {
                        haptics.buttonPress()
                        onContinue()
                    }
                )
                TextButton(
                    onClick = {
                        haptics.buttonPress()
                        onSkipRecommendations()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.ui_skip_for_now),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}


@Composable

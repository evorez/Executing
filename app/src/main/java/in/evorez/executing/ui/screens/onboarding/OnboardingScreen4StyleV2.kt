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
            Text(stringResource(R.string.ui_make_it_yours),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(stringResource(R.string.ui_swipe_to_explore_each_interactive_dashboard),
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
                                        Text(stringResource(R.string.ui_premium), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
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
                                        Text(stringResource(R.string.a11y_selected), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.onAccent)
                                    }
                                }
                            }
                            else -> {
                                Text(stringResource(R.string.ui_tap_to_select), style = MaterialTheme.typography.labelSmall, color = colors.accent)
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
                Text(stringResource(R.string.ui_you_re_ready),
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
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_dismiss), tint = style.inkPrimary)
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

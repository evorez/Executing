package `in`.evorez.executing.ui.components.premium

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.CapabilityPreviewKind
import `in`.evorez.executing.domain.engine.CommercialTier
import `in`.evorez.executing.domain.engine.ComparisonGroup
import `in`.evorez.executing.domain.engine.EditionShowcaseItem
import `in`.evorez.executing.domain.engine.LaunchOfferBannerModel
import `in`.evorez.executing.domain.engine.MembershipAccountState
import `in`.evorez.executing.domain.engine.MembershipStatusSummary
import `in`.evorez.executing.domain.engine.PremiumCapabilityShowcase
import `in`.evorez.executing.domain.engine.PremiumFaqItem
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.PremiumPlanOption
import `in`.evorez.executing.domain.engine.ProvisionalComparisonRow
import `in`.evorez.executing.domain.engine.TemporaryAccessPresentation
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.pressScale
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalMotionPolicy

@Composable
fun PremiumFeaturePreview(
    kind: CapabilityPreviewKind,
    modifier: Modifier = Modifier,
    onPreviewEdition: ((EditionShowcaseItem) -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    var selectedSwatchIndex by rememberSaveable { mutableIntStateOf(0) }

    Surface(
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surfaceRecessed,
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        when (kind) {
            CapabilityPreviewKind.EDITIONS -> {
                val featured = remember {
                    listOf(AppEdition.VERTEX, AppEdition.LUMINA, AppEdition.NEON)
                        .map { target -> PremiumPlanCatalog.editionShowcases.first { it.edition == target } }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    featured.forEach { item ->
                        val style = EditionShowcaseTokens.resolve(item.edition, EditionPreviewCatalog.defaultDarkFor(item.edition))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = onPreviewEdition != null) {
                                    haptics.buttonPress()
                                    onPreviewEdition?.invoke(item)
                                },
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            EditionCompactThumbnail(
                                edition = item.edition,
                                height = 122.dp
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = style.accent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            CapabilityPreviewKind.PERSONALIZATION,
            CapabilityPreviewKind.STUDIO -> {
                val swatches = listOf(
                    Color(0xFFD8B86A) to "Champagne",
                    Color(0xFF7CFF1B) to "Vertex Lime",
                    Color(0xFF00F5D4) to "Neon Cyan",
                    Color(0xFFB794F4) to "Lumina Violet"
                )
                val active = swatches[selectedSwatchIndex.coerceIn(0, swatches.lastIndex)]
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.ui_aabb_precision_display),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${active.second} · Light, Dark & AMOLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = active.first
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(active.first)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        swatches.forEachIndexed { idx, (swatch, _) ->
                            val isChosen = idx == selectedSwatchIndex
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (isChosen) 2.5.dp else 1.dp,
                                        color = if (isChosen) colors.textPrimary else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        haptics.segmentSwitch()
                                        selectedSwatchIndex = idx
                                    }
                            )
                        }
                    }
                }
            }

            CapabilityPreviewKind.INSIGHTS -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_execution_heatmap),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(stringResource(R.string.ui_88_14d_streak),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.accent
                        )
                    }
                    // 7x3 realistic contribution heatmap grid
                    val alphas = listOf(
                        0.20f, 0.55f, 0.85f, 0.40f, 0.95f, 0.70f, 1.0f,
                        0.60f, 0.85f, 0.30f, 0.75f, 0.90f, 0.85f, 0.95f,
                        0.45f, 0.90f, 1.0f, 0.80f, 0.65f, 0.95f, 1.0f
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (row in 0 until 3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val a = alphas[row * 7 + col]
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.accent.copy(alpha = a))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CapabilityPreviewKind.WIDGETS -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("STREAK", "14d", colors.accent),
                        Triple("WATER", "1.75 L", Color(0xFF38BDF8)),
                        Triple("FOCUS", "25:00", ExecutingPremiumTokens.ChampagneGold)
                    ).forEach { (label, valText, tint) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surface,
                            border = BorderStroke(ExecutingBorders.hairline, tint.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f).height(74.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = tint
                                )
                                Text(
                                    text = valText,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            CapabilityPreviewKind.HABIT_MANAGEMENT -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("Deep Reading", "0.5 / 1 hr", 0.5f),
                        Triple("Morning Hydration", "1.5 / 2 L", 0.75f)
                    ).forEach { (title, progress, frac) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surface,
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                    Text(progress, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = colors.accent)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(colors.borderSubtle)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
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

@Composable
fun TemporaryAccessCard(
    modifier: Modifier = Modifier,
    presentation: TemporaryAccessPresentation = PremiumPlanCatalog.defaultTemporaryRewardPreview,
    onViewRanks: (() -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val luminaStyle = EditionShowcaseTokens.resolve(presentation.previewedEdition, colors.isDark)

    Surface(
        shape = RoundedCornerShape(ExecutingRadii.lg),
        color = colors.surfaceElevated,
        border = BorderStroke(ExecutingBorders.hairline, luminaStyle.accent.copy(alpha = 0.42f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${presentation.requiredStreakDays} DAYS · ${presentation.milestoneRankName.uppercase(java.util.Locale.US)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
                color = luminaStyle.accent
            )
            Text(
                text = presentation.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = presentation.description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            if (onViewRanks != null) {
                OutlinedButton(
                    onClick = {
                        haptics.buttonPress()
                        onViewRanks()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    border = BorderStroke(ExecutingBorders.hairline, luminaStyle.accent.copy(alpha = 0.5f))
                ) {
                    Text(stringResource(R.string.ui_view_ranks_earned_progress),
                        color = luminaStyle.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun PremiumStatusCard(
    summary: MembershipStatusSummary,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String = "Explore Executing Premium"
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val haptics = LocalExecutingHaptics.current
    val isLifetime = summary.accountState == MembershipAccountState.LIFETIME_ACTIVE

    Surface(
        shape = RoundedCornerShape(ExecutingRadii.lg),
        color = palette.cardSurface,
        border = BorderStroke(
            ExecutingBorders.hairline,
            if (summary.commercialTier == CommercialTier.EXECUTING_PREMIUM) {
                ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.65f)
            } else {
                colors.borderSubtle
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MembershipEmblem(isLifetime = isLifetime, size = 38.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = summary.statusHeadline,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = summary.honestBillingNote,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.champagneGoldText
                    )
                }
            }

            Text(
                text = summary.statusDescription,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            OutlinedButton(
                onClick = {
                    haptics.buttonPress()
                    onActionClick()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                border = BorderStroke(ExecutingBorders.hairline, colors.border)
            ) {
                Text(actionLabel, color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun PremiumTrialSlot(
    modifier: Modifier = Modifier,
    trialOffer: `in`.evorez.executing.domain.engine.PremiumTrialOfferSpec = PremiumPlanCatalog.inactiveTrialOffer
) {
    if (!trialOffer.isEnabled || trialOffer.headline.isBlank()) return
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = palette.champagneGoldSoft,
        border = BorderStroke(ExecutingBorders.hairline, ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (trialOffer.badgeLabel.isNotBlank()) {
                Text(
                    text = trialOffer.badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.champagneGoldText
                )
            }
            Text(
                text = trialOffer.headline,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            if (trialOffer.postTrialPriceSummary.isNotBlank()) {
                Text(
                    text = trialOffer.postTrialPriceSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumUpgradeSheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onOpenPremiumPlans: () -> Unit,
    highlightedEdition: AppEdition? = null,
    contextBadge: String? = null
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var previewEdition by remember { mutableStateOf<AppEdition?>(null) }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!contextBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = palette.champagneGoldSoft
                ) {
                    Text(
                        text = contextBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.champagneGoldText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExecutingMonogramMark(size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            val featuredEditions = remember(highlightedEdition) {
                if (highlightedEdition != null && highlightedEdition != AppEdition.CLASSIC) {
                    (listOf(highlightedEdition) + listOf(AppEdition.VERTEX, AppEdition.LUMINA, AppEdition.NEON))
                        .distinct()
                        .take(3)
                } else {
                    listOf(AppEdition.VERTEX, AppEdition.LUMINA, AppEdition.NEON)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                featuredEditions.forEach { ed ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .clickable {
                                haptics.buttonPress()
                                previewEdition = ed
                            },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EditionCompactThumbnail(
                            edition = ed,
                            height = 108.dp
                        )
                        Text(
                            text = EditionPreviewCatalog.titleFor(ed),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(ExecutingRadii.md),
                color = colors.surfaceRecessed,
                border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = PremiumPlanCatalog.compactSummaryText(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.champagneGoldText
                    )
                    Text(stringResource(R.string.ui_purchases_coming_soon_your_current_setup_and_edits_stay_i),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text(stringResource(R.string.ui_not_now), color = colors.textSecondary)
                }
                Button(
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                        onOpenPremiumPlans()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExecutingPremiumTokens.ChampagneGold,
                        contentColor = ExecutingPremiumTokens.ObsidianCore
                    )
                ) {
                    Text(stringResource(R.string.ui_explore_plans), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    previewEdition?.let { ed ->
        FullScreenEditionPreview(
            initialEdition = ed,
            onDismiss = { previewEdition = null }
        )
    }
}

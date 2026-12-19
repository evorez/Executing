package `in`.evorez.executing.ui.components.premium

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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
fun PremiumBadge(
    text: String = "PREMIUM",
    modifier: Modifier = Modifier,
    isLifetime: Boolean = false,
    isLaunch: Boolean = false
) {
    val palette = ExecutingPremiumTokens.rememberPalette()
    val colors = ExecutingTheme.colors

    val containerColor = when {
        isLifetime -> ExecutingPremiumTokens.ObsidianCore
        isLaunch -> palette.champagneGoldSoft
        else -> palette.champagneGoldSoft
    }
    val borderColor = when {
        isLifetime -> ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.78f)
        isLaunch -> ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.52f)
        else -> ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.42f)
    }
    val contentColor = when {
        isLifetime -> ExecutingPremiumTokens.ChampagneGoldBright
        else -> if (colors.isDark) ExecutingPremiumTokens.ChampagneGoldBright else palette.champagneGoldText
    }

    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = containerColor,
        border = BorderStroke(ExecutingBorders.hairline, borderColor),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

/**
 * Membership emblem using the authentic original Executing E-check logo (`R.drawable.executing_logo`),
 * visually distinct from earned Discipline Rank badges.
 */
@Composable
fun MembershipEmblem(
    isLifetime: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val palette = ExecutingPremiumTokens.rememberPalette()
    val borderColor = if (isLifetime) ExecutingPremiumTokens.ChampagneGoldBright.copy(alpha = 0.78f) else palette.titanium.copy(alpha = 0.45f)
    val bgColor = if (isLifetime) ExecutingPremiumTokens.ObsidianCore else palette.obsidianElevated
    val desc = if (isLifetime) "Executing Lifetime emblem" else "Executing membership emblem"

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(if (isLifetime) 1.3.dp else 1.dp, borderColor),
        modifier = modifier
            .size(size)
            .semantics { contentDescription = desc }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.executing_logo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.72f)
            )
        }
    }
}

/**
 * Consumer luxury hero centerpiece on deep obsidian canvas with layered radial lighting,
 * 140dp dimensional monogram emblem, and concise brand copy.
 */
@Composable
fun PremiumHeroCenterpiece(
    modifier: Modifier = Modifier
) {
    val palette = ExecutingPremiumTokens.rememberPalette()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.obsidianHeroTop, palette.obsidianHeroBottom)
                )
            )
    ) {
        // Subtle top-center ambient champagne radial glow
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.14f),
                        ExecutingPremiumTokens.CrimsonPrecision.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.32f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width / 2f, size.height * 0.32f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExecutingPremiumHeroEmblem(size = 138.dp)

            Text(
                text = PremiumPlanCatalog.BRAND_TITLE,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.0.sp
                ),
                color = ExecutingPremiumTokens.ChampagneGoldBright,
                textAlign = TextAlign.Center
            )

            Text(
                text = PremiumPlanCatalog.HERO_HEADLINE,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 34.sp
                ),
                color = palette.heroTextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = PremiumPlanCatalog.HERO_SUBTITLE,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.heroTextSecondary,
                textAlign = TextAlign.Center
            )

            Text(
                text = PremiumPlanCatalog.BRAND_ATTRIBUTION,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = palette.titaniumMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/**
 * Horizontal interactive benefit showcase with authentic feature-specific miniature previews
 * and subtle pagination indicators.
 */
@Composable
fun PremiumBenefitShowcaseCarousel(
    showcases: List<PremiumCapabilityShowcase> = PremiumPlanCatalog.capabilityShowcases,
    onPreviewEdition: (EditionShowcaseItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val activeIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, (showcases.size - 1).coerceAtLeast(0)) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LazyRow(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(
                items = showcases,
                key = { _, item -> item.id }
            ) { _, showcase ->
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.xl),
                    color = palette.cardSurface,
                    border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                    modifier = Modifier.width(304.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = showcase.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = showcase.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                minLines = 2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        PremiumFeaturePreview(
                            kind = showcase.previewKind,
                            onPreviewEdition = onPreviewEdition
                        )
                    }
                }
            }
        }

        // Subtle pagination indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            showcases.forEachIndexed { index, _ ->
                val active = index == activeIndex
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(5.dp)
                        .width(if (active) 18.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) ExecutingPremiumTokens.ChampagneGold else colors.border
                        )
                )
            }
        }
    }
}

@Composable
fun LaunchOfferBanner(
    model: LaunchOfferBannerModel = PremiumPlanCatalog.launchOfferBanner,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PremiumBadge(text = model.eyebrow, isLaunch = true)
            Text(
                text = "Introductory pricing",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.champagneGoldText
            )
        }
        Text(
            text = model.body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

/**
 * Clean consumer-ready membership plan card.
 * Lifetime features an obsidian-to-black surface, engraved geometric sheen,
 * metallic gold rim, and distinct membership crest.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PremiumPlanCard(
    plan: PremiumPlanOption,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val policy = LocalMotionPolicy.current
    val haptics = LocalExecutingHaptics.current
    val interactionSource = remember { MutableInteractionSource() }

    val animDuration = if (policy.isOff) 0 else (180 * policy.durationScale).toInt().coerceAtLeast(60)
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else ExecutingBorders.hairline,
        animationSpec = if (policy.isOff) snap() else tween(animDuration),
        label = "premiumPlanBorderWidth"
    )
    val selectionScale by animateFloatAsState(
        targetValue = if (selected && plan.isLifetime && !policy.isOff) 1.01f else 1f,
        animationSpec = if (policy.isOff) snap() else tween(animDuration),
        label = "lifetimeSelectionScale"
    )
    val targetBorderColor = when {
        plan.isLifetime && selected -> ExecutingPremiumTokens.ChampagneGoldBright
        plan.isLifetime -> ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.48f)
        selected -> ExecutingPremiumTokens.ChampagneGold
        else -> colors.borderSubtle
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = if (policy.isOff) snap() else tween(animDuration),
        label = "premiumPlanBorderColor"
    )

    val lifetimeBrush = Brush.linearGradient(
        colors = listOf(palette.lifetimeTop, Color(0xFF0E0E13), palette.lifetimeBottom)
    )
    val standardContainer = when {
        selected -> colors.accentSoft.copy(alpha = if (colors.isDark) 0.24f else 0.35f)
        else -> palette.cardSurface
    }
    val primaryTextColor = if (plan.isLifetime) palette.heroTextPrimary else colors.textPrimary
    val secondaryTextColor = if (plan.isLifetime) palette.heroTextSecondary else colors.textSecondary
    val priceColor = when {
        plan.isLifetime -> ExecutingPremiumTokens.ChampagneGoldBright
        selected -> if (colors.isDark) ExecutingPremiumTokens.ChampagneGoldBright else colors.accent
        else -> colors.textPrimary
    }

    val a11yDescription = buildString {
        append(plan.title)
        append(", ")
        append(plan.heroPrice)
        append(" ")
        append(plan.billingUnit)
        plan.formattedMonthlyEquivalent?.let { append(", ").append(it) }
        plan.savingsLabel?.let { append(", ").append(it) }
        if (plan.isRecommended) append(", best value")
        if (selected) append(", selected")
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(selectionScale)
            .heightIn(min = 76.dp)
            .pressScale(interactionSource, targetScale = policy.pressScaleTarget)
            .clip(RoundedCornerShape(ExecutingRadii.lg))
            .then(
                if (plan.isLifetime) {
                    Modifier.background(lifetimeBrush)
                } else {
                    Modifier.background(standardContainer)
                }
            )
            .border(borderWidth, borderColor, RoundedCornerShape(ExecutingRadii.lg))
            .semantics(mergeDescendants = true) {
                this.selected = selected
                this.contentDescription = a11yDescription
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.RadioButton,
                onClick = {
                    haptics.segmentSwitch()
                    onSelect()
                }
            )
    ) {
        // Subtle engraved geometric pattern exclusively on Lifetime luxury card
        if (plan.isLifetime) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val step = 28.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.055f),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += step
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                selected && plan.isLifetime -> ExecutingPremiumTokens.ChampagneGoldBright
                                selected -> ExecutingPremiumTokens.ChampagneGold
                                else -> Color.Transparent
                            }
                        )
                        .border(
                            width = if (selected) 0.dp else 1.5.dp,
                            color = if (plan.isLifetime) ExecutingPremiumTokens.ChampagneGold else colors.textTertiary,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = ExecutingPremiumTokens.ObsidianCore,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (plan.isLifetime) {
                    MembershipEmblem(isLifetime = true, size = 34.dp)
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = plan.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = primaryTextColor
                        )
                        if (plan.badge.isNotBlank()) {
                            PremiumBadge(
                                text = plan.badge,
                                isLifetime = plan.isLifetime,
                                isLaunch = plan.isRecommended
                            )
                        }
                    }

                    Text(
                        text = if (plan.isLifetime) {
                            plan.billingDetail
                        } else {
                            val compactEq = plan.formattedMonthlyEquivalent?.replace("/month", "/mo")
                            when {
                                compactEq != null && plan.savingsLabel != null -> "$compactEq · ${plan.savingsLabel}"
                                else -> plan.tagline
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (plan.isLifetime) ExecutingPremiumTokens.ChampagneGold else secondaryTextColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = plan.heroPrice,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = priceColor
                )
                Text(
                    text = plan.billingUnit,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryTextColor
                )
            }
        }
    }
}

/**
 * Clean expandable Free vs Executing Premium comparison grouped by domain.
 */
@Composable
fun ExpandableComparisonSection(
    rows: List<ProvisionalComparisonRow> = PremiumPlanCatalog.comparisonRows,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val policy = LocalMotionPolicy.current
    val haptics = LocalExecutingHaptics.current
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(ExecutingRadii.md))
                .clickable {
                    haptics.buttonPress()
                    expanded = !expanded
                }
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Compare Free & Premium",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Core tracking, encrypted backup, App Lock & earned ranks stay free.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse comparison" else "Expand comparison",
                tint = colors.textSecondary
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (policy.isOff) fadeIn(snap()) else fadeIn(tween(180)) + expandVertically(),
            exit = if (policy.isOff) fadeOut(snap()) else fadeOut(tween(140)) + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ComparisonGroup.entries.forEach { group ->
                    val groupRows = rows.filter { it.group == group }
                    if (groupRows.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = group.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = palette.champagneGoldText
                            )
                            groupRows.forEach { row ->
                                PremiumComparisonRow(row = row)
                            }
                        }
                    }
                }
                Text(
                    text = "All features remain accessible in early access. Specific Premium boundaries are provisional.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }
        }
    }
}

@Composable
fun PremiumComparisonRow(
    row: ProvisionalComparisonRow,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = row.featureTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            )
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (row.alwaysFreeGuarantee) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = colors.success,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (row.alwaysFreeGuarantee) "Free · ${row.freeValue}" else row.premiumValue,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (row.alwaysFreeGuarantee) colors.success else palette.champagneGoldText
                    )
                }
                if (!row.alwaysFreeGuarantee) {
                    Text(
                        text = "Free: ${row.freeValue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
        HorizontalDivider(thickness = ExecutingBorders.hairline, color = colors.borderSubtle.copy(alpha = 0.65f))
    }
}

@Composable
fun PremiumFaqSection(
    items: List<PremiumFaqItem> = PremiumPlanCatalog.faqItems,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val policy = LocalMotionPolicy.current
    val haptics = LocalExecutingHaptics.current
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Frequently Asked Questions",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() }.padding(bottom = 4.dp)
        )

        items.forEach { faq ->
            val isOpen = expandedId == faq.id
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptics.buttonPress()
                            expandedId = if (isOpen) null else faq.id
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = faq.question,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Icon(
                        imageVector = if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                }
                AnimatedVisibility(
                    visible = isOpen,
                    enter = if (policy.isOff) fadeIn(snap()) else fadeIn(tween(150)) + expandVertically(),
                    exit = if (policy.isOff) fadeOut(snap()) else fadeOut(tween(120)) + shrinkVertically()
                ) {
                    Text(
                        text = faq.answer,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                HorizontalDivider(thickness = ExecutingBorders.hairline, color = colors.borderSubtle.copy(alpha = 0.65f))
            }
        }
    }
}

@Composable
fun PremiumFeatureCard(
    showcase: PremiumCapabilityShowcase,
    onActionClick: (() -> Unit)? = null,
    actionLabel: String = "Explore",
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val haptics = LocalExecutingHaptics.current

    Surface(
        shape = RoundedCornerShape(ExecutingRadii.lg),
        color = palette.cardSurface,
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
        modifier = modifier.fillMaxWidth()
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
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val icon = when (showcase.previewKind) {
                        CapabilityPreviewKind.EDITIONS -> Icons.Outlined.Palette
                        CapabilityPreviewKind.INSIGHTS -> Icons.Outlined.ShowChart
                        CapabilityPreviewKind.WIDGETS -> Icons.Outlined.Widgets
                        CapabilityPreviewKind.PERSONALIZATION,
                        CapabilityPreviewKind.STUDIO -> Icons.Outlined.Tune
                        CapabilityPreviewKind.HABIT_MANAGEMENT -> Icons.Outlined.AutoAwesome
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.champagneGoldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = palette.champagneGoldText, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = showcase.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = showcase.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                PremiumBadge(text = showcase.highlightMetric)
            }

            PremiumFeaturePreview(kind = showcase.previewKind)

            if (onActionClick != null) {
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
}

/**
 * Rich, feature-authentic miniature interactive visual demonstrations (Section 4).
 * Zero identical generic progress bars: each preview demonstrates its real UI surface.
 */
@Composable
fun PremiumFeaturePreview(
    kind: CapabilityPreviewKind,
    onPreviewEdition: ((EditionShowcaseItem) -> Unit)? = null,
    modifier: Modifier = Modifier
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
                        val style = EditionShowcaseTokens.resolve(item.edition, colors.isDark)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(listOf(style.bgTop, style.bgBottom)))
                                .border(1.dp, style.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .clickable(enabled = onPreviewEdition != null) {
                                    haptics.buttonPress()
                                    onPreviewEdition?.invoke(item)
                                }
                                .padding(8.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = style.accent,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = style.cardColor,
                                border = BorderStroke(0.7.dp, style.borderColor)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(style.accent)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.45f)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(style.secondaryAccent.copy(alpha = 0.7f))
                                    )
                                }
                            }
                            Text(
                                text = "Preview",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = style.textSecondary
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
                            Text(
                                text = "AaBb · Precision Display",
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
                        Text(
                            text = "Execution Heatmap",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "88 · 14d Streak",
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
    presentation: TemporaryAccessPresentation = PremiumPlanCatalog.defaultTemporaryRewardPreview,
    onViewRanks: (() -> Unit)? = null,
    modifier: Modifier = Modifier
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
                text = "${presentation.requiredStreakDays} DAYS · ${presentation.milestoneRankName.uppercase()}",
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
                    Text(
                        text = "View Ranks & Earned Progress",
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
    actionLabel: String = "Explore Executing Premium",
    modifier: Modifier = Modifier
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumUpgradeSheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onOpenPremiumPlans: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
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
                    Text(
                        text = "Purchases coming soon. Explore plans, editions, and upcoming features freely.",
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
                    Text("Not Now", color = colors.textSecondary)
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
                    Text("View Plans", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun EditionMiniatureCard(
    item: EditionShowcaseItem,
    isCurrentAppEdition: Boolean,
    onPreviewEdition: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val style = EditionShowcaseTokens.resolve(item.edition, colors.isDark)
    val haptics = LocalExecutingHaptics.current

    Surface(
        shape = RoundedCornerShape(ExecutingRadii.lg),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isCurrentAppEdition) 1.8.dp else ExecutingBorders.hairline,
            color = if (isCurrentAppEdition) style.accent else style.borderColor
        ),
        modifier = modifier
            .width(156.dp)
            .clip(RoundedCornerShape(ExecutingRadii.lg))
            .background(Brush.verticalGradient(listOf(style.bgTop, style.bgBottom)))
            .clickable {
                haptics.buttonPress()
                onPreviewEdition()
            }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = style.textPrimary
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(style.accent)
                )
            }
            Text(
                text = item.surfaceStyleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = style.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-screen temporary non-persistent preview of any of the 6 Editions.
 * Never mutates AppSettings.appEdition or grants entitlements.
 */
@Composable
fun FullScreenEditionPreviewOverlay(
    item: EditionShowcaseItem,
    onSelectEdition: (EditionShowcaseItem) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val style = EditionShowcaseTokens.resolve(item.edition, colors.isDark)
    val haptics = LocalExecutingHaptics.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(style.bgTop, style.bgBottom)))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "EDITION PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = style.accent
                        )
                        Text(
                            text = "${item.title} Edition",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = style.textPrimary
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(style.cardColor)
                            .border(1.dp, style.borderColor, CircleShape)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close edition preview", tint = style.textPrimary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PremiumPlanCatalog.editionShowcases.forEach { candidate ->
                        val active = candidate.edition == item.edition
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) style.accent else style.cardColor,
                            border = BorderStroke(1.dp, if (active) style.accent else style.borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable {
                                    haptics.segmentSwitch()
                                    onSelectEdition(candidate)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                                Text(
                                    text = candidate.title.take(4),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) style.bgTop else style.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = style.cardColor,
                    border = BorderStroke(1.dp, style.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = item.surfaceStyleLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                                    color = style.accent
                                )
                                Text(
                                    text = "Today's Execution",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = style.textPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = style.accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "4 / 5 Done",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = style.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        listOf(
                            "Deep Focus Block" to "45m · Completed",
                            "Hydration Target" to "2.0 / 2.5 L",
                            "Evening Review" to "Scheduled 21:00"
                        ).forEach { (task, meta) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = style.bgTop.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, style.borderColor)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(task, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = style.textPrimary)
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = style.textSecondary)
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = style.cardColor,
                    border = BorderStroke(1.dp, style.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textPrimary
                        )
                        item.previewChecklist.forEach { bullet ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = style.accent, modifier = Modifier.size(16.dp))
                                Text(bullet, style = MaterialTheme.typography.bodySmall, color = style.textSecondary)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = style.accent,
                        contentColor = style.bgTop
                    )
                ) {
                    Text("Close Preview", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

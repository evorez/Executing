package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.PremiumPlanId
import `in`.evorez.executing.domain.engine.PricingScheduleMode
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.premium.EditionMiniatureCard
import `in`.evorez.executing.ui.components.premium.ExecutingMonogramMark
import `in`.evorez.executing.ui.components.premium.ExecutingPremiumTokens
import `in`.evorez.executing.ui.components.premium.ExpandableComparisonSection
import `in`.evorez.executing.ui.components.premium.FullScreenEditionPreviewOverlay
import `in`.evorez.executing.ui.components.premium.LaunchOfferBanner
import `in`.evorez.executing.ui.components.premium.PremiumBenefitShowcaseCarousel
import `in`.evorez.executing.ui.components.premium.PremiumFaqSection
import `in`.evorez.executing.ui.components.premium.PremiumHeroCenterpiece
import `in`.evorez.executing.ui.components.premium.PremiumPlanCard
import `in`.evorez.executing.ui.components.premium.PremiumStatusCard
import `in`.evorez.executing.ui.components.premium.TemporaryAccessCard
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun PremiumPlansScreen(
    entitlementState: EntitlementState,
    onBack: () -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    activeEdition: AppEdition = AppEdition.CLASSIC
) {
    val colors = ExecutingTheme.colors
    val palette = ExecutingPremiumTokens.rememberPalette()
    val haptics = LocalExecutingHaptics.current
    val listState = rememberLazyListState()

    var selectedPlanKey by rememberSaveable {
        mutableStateOf(PremiumPlanCatalog.initialSuggestedPlanId.name)
    }
    var temporaryPreviewEditionKey by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var showComingSoonDialog by rememberSaveable { mutableStateOf(false) }
    var showRestoreDialog by rememberSaveable { mutableStateOf(false) }

    val selectedPlanId = remember(selectedPlanKey) {
        PremiumPlanId.fromKey(selectedPlanKey)
    }
    val plans = remember {
        PremiumPlanCatalog.plansFor(PricingScheduleMode.LAUNCH)
    }
    val selectedPlan = remember(plans, selectedPlanId) {
        plans.firstOrNull { it.id == selectedPlanId } ?: plans.first { it.id == PremiumPlanId.YEARLY }
    }
    val liveMembershipSummary = remember(entitlementState) {
        PremiumPlanCatalog.resolveMembershipSummary(
            entitlementState = entitlementState,
            billingAvailable = false
        )
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            // 1. Close / back navigation
            Surface(
                color = palette.obsidianHeroTop,
                border = BorderStroke(ExecutingBorders.hairline, ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptics.buttonPress()
                                onBack()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Close Executing Premium",
                                tint = palette.heroTextPrimary
                            )
                        }
                        ExecutingMonogramMark(size = 26.dp)
                        Text(
                            text = "Executing Premium",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.heroTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(
                        onClick = {
                            haptics.buttonPress()
                            onBack()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Continue Free",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.heroTextSecondary
                        )
                    }
                }
            }
        },
        bottomBar = {
            // 10. Sticky selected-plan CTA area
            Surface(
                color = if (selectedPlan.isLifetime) palette.obsidianCard else colors.surfaceElevated,
                border = BorderStroke(
                    width = ExecutingBorders.hairline,
                    color = if (selectedPlan.isLifetime) {
                        ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.55f)
                    } else {
                        colors.borderSubtle
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "${selectedPlan.title} · ${selectedPlan.heroPrice} ${selectedPlan.billingUnit}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (selectedPlan.isLifetime) palette.heroTextPrimary else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedPlan.savingsLabel ?: selectedPlan.billingCadenceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedPlan.isLifetime) {
                                    ExecutingPremiumTokens.ChampagneGold
                                } else {
                                    colors.textSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Purchases coming soon",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.champagneGoldText
                        )
                    }

                    Button(
                        onClick = {
                            haptics.buttonPress()
                            showComingSoonDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExecutingPremiumTokens.ChampagneGold,
                            contentColor = ExecutingPremiumTokens.ObsidianCore
                        )
                    ) {
                        Text(
                            text = when (selectedPlan.id) {
                                PremiumPlanId.LIFETIME -> "Get Lifetime Access · ${selectedPlan.heroPrice}"
                                else -> "Continue with ${selectedPlan.title} · ${selectedPlan.heroPrice}"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("premium_plans_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 2. Premium emblem and headline
            item(key = "section_hero") {
                PremiumHeroCenterpiece()
            }

            // 3. Short interactive benefit showcase + quick 6-edition strip
            item(key = "section_benefit_showcase") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "CRAFTED FOR DAILY EXECUTION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.0.sp
                        ),
                        color = palette.champagneGoldText,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .semantics { heading() }
                    )

                    PremiumBenefitShowcaseCarousel(
                        onPreviewEdition = { editionItem ->
                            temporaryPreviewEditionKey = editionItem.edition.name
                        }
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = PremiumPlanCatalog.editionShowcases,
                            key = { it.edition.name }
                        ) { editionItem ->
                            EditionMiniatureCard(
                                item = editionItem,
                                isCurrentAppEdition = editionItem.edition == activeEdition,
                                onPreviewEdition = {
                                    temporaryPreviewEditionKey = editionItem.edition.name
                                }
                            )
                        }
                    }
                }
            }

            // 4. Launch offer + 5. Interactive pricing selector
            item(key = "section_pricing") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LaunchOfferBanner()

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useTwoByTwo = maxWidth >= 600.dp
                        if (useTwoByTwo) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                plans.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { plan ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                PremiumPlanCard(
                                                    plan = plan,
                                                    selected = plan.id == selectedPlan.id,
                                                    onSelect = { selectedPlanKey = plan.id.name }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                plans.forEach { plan ->
                                    PremiumPlanCard(
                                        plan = plan,
                                        selected = plan.id == selectedPlan.id,
                                        onSelect = { selectedPlanKey = plan.id.name }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Expandable feature comparison
            item(key = "section_comparison") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = ExecutingBorders.hairline, color = colors.borderSubtle.copy(alpha = 0.7f))
                    ExpandableComparisonSection(initiallyExpanded = false)
                }
            }

            // 7. Frequently asked questions + earned discovery card
            item(key = "section_faq_and_discovery") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    PremiumFaqSection()

                    TemporaryAccessCard(
                        presentation = PremiumPlanCatalog.defaultTemporaryRewardPreview,
                        onViewRanks = onOpenRanksAndRewards
                    )
                }
            }

            // 8. Membership and restoration information + 9. Privacy & terms
            item(key = "section_membership_and_privacy") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PremiumStatusCard(
                        summary = liveMembershipSummary,
                        actionLabel = "Restore Purchases",
                        onActionClick = { showRestoreDialog = true }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                        )
                        Text(
                            text = "Executing is private and local-first. Purchases are not enabled in this release; when Google Play Billing launches, subscriptions can be managed or cancelled anytime in Google Play.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }
        }
    }

    // Non-persistent 6-edition preview overlay
    temporaryPreviewEditionKey?.let { key ->
        val editionItem = PremiumPlanCatalog.editionShowcases.firstOrNull { it.edition.name == key }
        if (editionItem != null) {
            FullScreenEditionPreviewOverlay(
                item = editionItem,
                onSelectEdition = { next -> temporaryPreviewEditionKey = next.edition.name },
                onDismiss = { temporaryPreviewEditionKey = null }
            )
        }
    }

    if (showComingSoonDialog) {
        AlertDialog(
            onDismissRequest = { showComingSoonDialog = false },
            title = {
                Text(
                    text = "Purchases coming soon",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "${selectedPlan.title} (${selectedPlan.heroPrice} · ${selectedPlan.billingUnit}) is not yet open for purchase in this release. No charge has been made, and all core features remain active on Free.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showComingSoonDialog = false }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = {
                Text(
                    text = "Purchases coming soon",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Google Play Billing is not active in this release. Once launched, you can restore any prior subscription or Lifetime purchase here.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

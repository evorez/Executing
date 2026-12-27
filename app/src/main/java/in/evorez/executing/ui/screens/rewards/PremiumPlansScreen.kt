package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ExecutingApplication
import `in`.evorez.executing.R
import `in`.evorez.executing.data.billing.FakeBillingGateway
import `in`.evorez.executing.domain.billing.BillingConnectionState
import `in`.evorez.executing.domain.billing.BillingGateway
import `in`.evorez.executing.domain.billing.BillingLaunchResult
import `in`.evorez.executing.domain.billing.BillingProducts
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.PremiumPlanId
import `in`.evorez.executing.domain.entitlement.InternalAccessPolicy
import `in`.evorez.executing.domain.engine.PricingScheduleMode
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.findHostActivity
import `in`.evorez.executing.ui.components.ExecutingSystemBarsEffect
import `in`.evorez.executing.ui.components.premium.EditionPreviewCarousel
import `in`.evorez.executing.ui.components.premium.ExecutingPremiumTokens
import `in`.evorez.executing.ui.components.premium.ExpandableComparisonSection
import `in`.evorez.executing.ui.components.premium.FullScreenEditionPreview
import `in`.evorez.executing.ui.components.premium.PremiumFaqSection
import `in`.evorez.executing.ui.components.premium.PremiumPlanCard
import `in`.evorez.executing.ui.components.premium.PremiumStatusCard
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.theme.LocalMotionPolicy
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
    val haptics = LocalExecutingHaptics.current
    val listState = rememberLazyListState()
    val safeInsets = rememberSafeAreaInsets()

    var selectedPlanKey by rememberSaveable {
        mutableStateOf(PremiumPlanCatalog.initialSuggestedPlanId.name)
    }
    var temporaryPreviewEditionKey by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var benefitsExpanded by rememberSaveable { mutableStateOf(false) }
    var previewsExpanded by rememberSaveable { mutableStateOf(false) }
    var faqExpanded by rememberSaveable { mutableStateOf(false) }
    var purchaseMessage by remember { mutableStateOf<String?>(null) }
    var restoreMessage by remember { mutableStateOf<String?>(null) }

    // P13: the paywall never talks to Play Billing directly — it reads the single gateway that
    // ExecutingApplication injected (a Fake one in JVM/preview, so no native library is touched).
    val context = LocalContext.current
    // P13.1: the paywall must never cast the Compose context to Activity — inside Compose the
    // context is often a ContextThemeWrapper/ContextImpl, which throws ClassCastException. The
    // canonical resolver walks the ContextWrapper chain and returns null instead.
    val hostActivity = remember(context) { runCatching { context.findHostActivity() }.getOrNull() }
    val billingGateway: BillingGateway = remember(context) {
        (context.applicationContext as? ExecutingApplication)?.billingGateway
            ?: FakeBillingGateway(initiallyConnected = false)
    }
    val billingProducts by billingGateway.products.collectAsStateWithLifecycle()
    val billingConnection by billingGateway.connectionState.collectAsStateWithLifecycle()
    val billingError by billingGateway.lastError.collectAsStateWithLifecycle()
    val billingConnected = billingConnection == BillingConnectionState.CONNECTED

    val selectedPlanId = remember(selectedPlanKey) {
        PremiumPlanId.fromKey(selectedPlanKey)
    }
    val catalogPlans = remember {
        PremiumPlanCatalog.plansFor(PricingScheduleMode.LAUNCH)
    }
    // Live localized price from Play when the product exists; catalogue price otherwise. A missing
    // product (not published yet, offline, review device) can never blank the paywall.
    val plans = remember(catalogPlans, billingProducts) {
        catalogPlans.map { plan ->
            val live = billingProducts[BillingProducts.productIdFor(plan.id)]
                ?.formattedPrice?.trim().orEmpty()
            when {
                live.isBlank() -> plan.copy(
                    heroPrice = plan.heroPrice.ifBlank { BillingProducts.fallbackPriceFor(plan.id) }
                )
                plan.isLifetime -> plan.copy(heroPrice = live)
                // Play's price string already carries its cadence ("₹99/mo"), so drop the duplicate.
                else -> plan.copy(heroPrice = live, billingUnit = "")
            }
        }
    }
    val selectedPlan = remember(plans, selectedPlanId) {
        plans.firstOrNull { it.id == selectedPlanId } ?: plans.first { it.id == PremiumPlanId.YEARLY }
    }
    val liveMembershipSummary = remember(entitlementState, billingConnected) {
        PremiumPlanCatalog.resolveMembershipSummary(
            entitlementState = entitlementState,
            billingAvailable = billingConnected
        )
    }
    // P14: owner/internal build — every Pro surface is already unlocked by EntitlementManager.
    val internalUnlock = InternalAccessPolicy.FULL_PRO_UNLOCK
    val minimalGold = ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.85f)

    ExecutingSystemBarsEffect(
        lightStatusBars = !colors.isDark,
        lightNavigationBars = !(selectedPlan.isLifetime || colors.isDark)
    )

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = colors.surfaceElevated,
                border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = safeInsets.top + 4.dp,
                            start = safeInsets.start + 6.dp,
                            end = safeInsets.end + 8.dp,
                            bottom = 6.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptics.buttonPress()
                                onBack()
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.a11y_close_executing_premium),
                                tint = colors.textPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF000000)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.executing_logo),
                                contentDescription = stringResource(R.string.a11y_executing_logo_2),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Text(
                            text = "Executing Premium",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(
                        onClick = {
                            haptics.buttonPress()
                            onBack()
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = "Continue Free",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = colors.surfaceElevated,
                border = BorderStroke(
                    width = ExecutingBorders.hairline,
                    color = if (selectedPlan.isLifetime) {
                        minimalGold.copy(alpha = 0.50f)
                    } else {
                        colors.borderSubtle
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = safeInsets.start + 16.dp,
                            end = safeInsets.end + 16.dp,
                            top = 10.dp,
                            bottom = safeInsets.bottom + 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedPlan.title} · ${selectedPlan.heroPrice} ${selectedPlan.billingUnit}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = when {
                                internalUnlock -> "Pro Active"
                                billingConnected -> "Google Play"
                                billingConnection == BillingConnectionState.CONNECTING -> "Connecting…"
                                else -> "Offline · Play unavailable"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }

                    Button(
                        onClick = {
                            // P14: an internal build is already fully unlocked — say so instead of
                            // asking the owner to buy their own app.
                            if (internalUnlock) {
                                haptics.buttonPress()
                                purchaseMessage = "Executing Pro is already active on this internal " +
                                    "build — every feature is unlocked and no purchase is needed."
                                return@Button
                            }
                            // P13.1: NOTHING in this lambda may throw. A sideloaded APK without
                            // Play Console products, a ContextWrapper instead of an Activity, a
                            // disconnected BillingClient — all of it becomes a dialog, never a crash.
                            purchaseMessage = runCatching {
                                haptics.buttonPress()
                                val plan = selectedPlan
                                val productId = BillingProducts.productIdFor(plan.id)
                                val offerToken = billingProducts[productId]?.offerToken
                                runCatching { billingGateway.startConnection() }
                                val activity = hostActivity
                                if (activity == null) {
                                    return@runCatching "Google Play needs the app window to be open. " +
                                        "Please go back and open Executing Premium again."
                                }
                                val launch = runCatching {
                                    billingGateway.launchBillingFlow(activity, productId, offerToken)
                                }.getOrElse { error ->
                                    BillingLaunchResult.failure(
                                        PAYWALL_GUARD_CODE,
                                        "Google Play could not open the purchase sheet. " +
                                            "Please try again."
                                    ).also { android.util.Log.w("Paywall", "launch failed", error) }
                                }
                                if (launch.launched) {
                                    null
                                } else {
                                    launch.message.ifBlank {
                                        "Google Play did not open the purchase sheet. Please try again."
                                    }
                                }
                            }.getOrElse { error ->
                                android.util.Log.w("Paywall", "purchase tap failed", error)
                                "Google Play could not start the purchase. Your plan is unchanged — " +
                                    "please try again."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = minimalGold,
                            contentColor = ExecutingPremiumTokens.ObsidianCore
                        )
                    ) {
                        Text(
                            text = when {
                                internalUnlock -> "Executing Pro Active"
                                selectedPlan.id == PremiumPlanId.LIFETIME ->
                                    "Unlock Lifetime · ${selectedPlan.heroPrice}"
                                else -> "Continue · ${selectedPlan.heroPrice} ${selectedPlan.billingUnit}"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // P13.1: if Play said something (products not published, unavailable,
                    // disconnected) the user can see it here instead of the app dying silently.
                    val playNote = billingError
                    if (!playNote.isNullOrBlank()) {
                        Text(
                            text = "Play: $playNote",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            maxLines = 2,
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
                .padding(start = safeInsets.start, end = safeInsets.end)
                .testTag("premium_plans_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Compact Heading with original E-check branding
            item(key = "section_compact_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.executing_logo),
                            contentDescription = stringResource(R.string.a11y_executing_emblem),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.semantics(mergeDescendants = true) { heading() }
                        ) {
                            Text(
                                text = "Choose your ",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "experience",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.accent
                            )
                        }
                        Text(
                            text = "Habits, Diary and Library stay yours. Premium adds the shield.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // 1b. Honest free baseline: what the app already does with no purchase
            item(key = "section_free_baseline") {
                PremiumSelectionSurface(
                    selected = entitlementState.effectiveTier == AccessTier.FREE,
                    accent = colors.accent,
                    label = "FREE BASELINE",
                    title = "Core tracking & encrypted backup",
                    detail = "Unlimited habits, reminders, Diary and local Drive backup. Included — no purchase needed.",
                    trailing = "Included"
                )
            }

            // 1c. P14 — internal build banner: the paywall says plainly that Pro is already active.
            if (internalUnlock) {
                item(key = "section_internal_pro_active") {
                    PremiumSelectionSurface(
                        selected = true,
                        accent = minimalGold,
                        label = "EXECUTING PRO ACTIVE",
                        title = "Internal build — everything unlocked",
                        detail = "All six editions, Distraction Shield, custom focus profiles, pro icons, " +
                            "multi-timetables, advanced widgets and deep insights are active. No purchase needed.",
                        trailing = "Active"
                    )
                }
            }

            // 2. Immediately visible pricing plans (₹99, ₹249, ₹799, ₹1,499)
            item(key = "section_pricing") {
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

            // 3. Collapsible Benefits
            item(key = "section_benefits_collapsible") {
                CollapsiblePremiumPanel(
                    title = "What's included in Premium",
                    subtitle = "${PremiumPlanCatalog.includedFeatures.size} capabilities across Editions, Diary, Library & Insights",
                    expanded = benefitsExpanded,
                    onToggle = {
                        haptics.buttonPress()
                        benefitsExpanded = !benefitsExpanded
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumPlanCatalog.includedFeatures.forEach { (title, detail) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = minimalGold,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Collapsible Comparison
            item(key = "section_comparison") {
                ExpandableComparisonSection(initiallyExpanded = false)
            }

            // 5. Optional Edition Previews (collapsed by default; full-screen preview on tap)
            item(key = "section_edition_previews") {
                CollapsiblePremiumPanel(
                    title = "Preview all 6 Editions",
                    subtitle = "Classic, Vertex, Neon, Lumina, Mochi & Aura",
                    expanded = previewsExpanded,
                    onToggle = {
                        haptics.buttonPress()
                        previewsExpanded = !previewsExpanded
                    }
                ) {
                    EditionPreviewCarousel(
                        currentEdition = activeEdition,
                        onOpenFullScreen = { edition ->
                            temporaryPreviewEditionKey = edition.name
                        }
                    )
                }
            }

            // 6. Collapsible FAQ
            item(key = "section_faq") {
                CollapsiblePremiumPanel(
                    title = "Frequently Asked Questions",
                    subtitle = "Billing, editions, offline access & earned rewards",
                    expanded = faqExpanded,
                    onToggle = {
                        haptics.buttonPress()
                        faqExpanded = !faqExpanded
                    }
                ) {
                    PremiumFaqSection()
                }
            }

            // 7. Membership Status, Restore Purchases, Earned Ranks & Continue Free
            item(key = "section_footer") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PremiumStatusCard(
                        summary = liveMembershipSummary,
                        actionLabel = "Restore Purchases",
                        onActionClick = {
                            haptics.buttonPress()
                            restoreMessage = "Checking Google Play for your purchases…"
                            billingGateway.restorePurchases { restored, message ->
                                restoreMessage = message.ifBlank {
                                    if (restored) "Purchases restored." else "No active subscription found."
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // P3 Part 2: single "Continue Free" escape lives in the header. The footer
                        // keeps only the honest earned-passes entry point (no duplicate CTA).
                        TextButton(onClick = onOpenRanksAndRewards) {
                            Text(
                                text = "Earn Temporary Passes via Ranks",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(15.dp).padding(top = 2.dp)
                        )
                        Text(
                            text = "Private & local-first. Subscriptions and the lifetime unlock are billed and managed by Google Play; cancel anytime in Play Store → Payments & subscriptions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }
        }
    }

    temporaryPreviewEditionKey?.let { key ->
        val edition = AppEdition.entries.firstOrNull { it.name == key }
        if (edition != null) {
            FullScreenEditionPreview(
                initialEdition = edition,
                onDismiss = { temporaryPreviewEditionKey = null }
            )
        }
    }

    purchaseMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { purchaseMessage = null },
            title = {
                Text(
                    text = "Google Play",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(text = message, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                TextButton(onClick = { purchaseMessage = null }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    restoreMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { restoreMessage = null },
            title = {
                Text(
                    text = "Restore Purchases",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(text = message, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                TextButton(onClick = { restoreMessage = null }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun CollapsiblePremiumPanel(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        color = colors.surfaceElevated,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = colors.textSecondary
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(
                        thickness = ExecutingBorders.hairline,
                        color = colors.borderSubtle.copy(alpha = 0.7f)
                    )
                    content()
                }
            }
        }
    }
}

/**
 * Premium selection card: 20dp radius, half-pixel hairline when idle, 2dp accent border + tint when
 * selected, uppercase eyebrow, bold title and a muted trailing label.
 */
@Composable
private fun PremiumSelectionSurface(
    selected: Boolean,
    accent: Color,
    label: String,
    title: String,
    detail: String,
    trailing: String
) {
    val colors = ExecutingTheme.colors
    val policy = LocalMotionPolicy.current
    val animDuration = if (policy.isOff) 0 else (180 * policy.durationScale).toInt().coerceAtLeast(60)
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else colors.borderSubtle,
        animationSpec = if (policy.isOff) snap() else tween(animDuration),
        label = "selectionSurfaceBorder"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else ExecutingBorders.hairline,
        animationSpec = if (policy.isOff) snap() else tween(animDuration),
        label = "selectionSurfaceBorderWidth"
    )
    val container by animateColorAsState(
        targetValue = if (selected) colors.accentSoft.copy(alpha = if (colors.isDark) 0.26f else 0.45f) else colors.surface,
        animationSpec = if (policy.isOff) snap() else tween(animDuration),
        label = "selectionSurfaceContainer"
    )

    Surface(
        shape = RoundedCornerShape(ExecutingRadii.cardLarge),
        color = container,
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textTertiary
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

/**
 * P13.1 — local guard code used when the paywall itself stops a purchase (no Play involvement).
 * Play's own response codes are positive values, so this can never be confused with them.
 */
private const val PAYWALL_GUARD_CODE = -1

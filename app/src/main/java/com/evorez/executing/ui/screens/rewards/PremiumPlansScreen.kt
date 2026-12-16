package com.evorez.executing.ui.screens.rewards

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.domain.engine.EntitlementState
import com.evorez.executing.domain.engine.PremiumPlanCatalog
import com.evorez.executing.domain.engine.PremiumPlanId
import com.evorez.executing.domain.engine.PremiumPlanOption
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun PremiumPlansScreen(
    entitlementState: EntitlementState,
    onBack: () -> Unit,
    onOpenRanksAndRewards: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current

    var selectedPlanId by rememberSaveable { mutableStateOf(PremiumPlanId.ANNUAL) }
    var checkoutPreviewPlan by remember { mutableStateOf<PremiumPlanOption?>(null) }

    val selectedPlan = PremiumPlanCatalog.byId(selectedPlanId)
    val glassAlpha = if (resolved.liteMode || !resolved.glassEnabled) 1f else resolved.effectiveTransparency.coerceIn(0.68f, 0.96f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Premium Plans",
            onBack = onBack,
            actions = {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = if (entitlementState.isLifetime) {
                            "${entitlementState.effectiveTier.displayName} · Lifetime"
                        } else {
                            entitlementState.effectiveTier.displayName
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Redesigned Atmospheric Hero Banner
            item(key = "premium_hero") {
                val heroGradient = if (colors.isDark) {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF14182B),
                            colors.accent.copy(alpha = 0.30f),
                            Color(0xFF0E1322)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF171A2E),
                            Color(0xFF23294D),
                            colors.accent.copy(alpha = 0.78f)
                        )
                    )
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(heroGradient)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "EXECUTING FULL PREMIUM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = Color(0xFFFDE68A)
                                )
                                Text(
                                    text = "Built for relentless consistency",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 21.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        Text(
                            text = "Start from ₹49 for your first month or lock in ₹24.92/month on Annual — plus a single ₹499 Lifetime option.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = Color.White.copy(alpha = 0.84f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroPillBadge("6 Editions", Modifier.weight(1f))
                            HeroPillBadge("26 Widgets", Modifier.weight(1f))
                            HeroPillBadge("Drive Sync", Modifier.weight(1f))
                        }
                    }
                }
            }

            // 2. Segmented Tab Bar for Monthly | Annual | Lifetime
            item(key = "plan_tabs") {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceElevated.copy(alpha = glassAlpha),
                    border = BorderStroke(1.dp, colors.border.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PremiumPlanCatalog.plans.forEach { plan ->
                            val isSelected = plan.id == selectedPlanId
                            val pillColor by animateColorAsState(
                                targetValue = if (isSelected) colors.accent else Color.Transparent,
                                animationSpec = tween(if (reduceMotion) 0 else 180),
                                label = "planTabBg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(pillColor)
                                    .clickable {
                                        haptics.buttonPress()
                                        selectedPlanId = plan.id
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) colors.onAccent else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 3. Redesigned Interactive Plan Cards
            item(key = "plan_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PremiumPlanCatalog.plans.forEach { plan ->
                        PremiumPlanOptionCard(
                            plan = plan,
                            selected = plan.id == selectedPlanId,
                            reduceMotion = reduceMotion,
                            glassAlpha = glassAlpha,
                            onSelect = {
                                haptics.buttonPress()
                                selectedPlanId = plan.id
                            }
                        )
                    }
                }
            }

            // 4. Primary Action Card for the Selected Plan
            item(key = "selected_cta") {
                ExecutingCard(customPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${selectedPlan.title} Plan Selected",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = selectedPlan.headlineSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.accentSoft
                            ) {
                                Text(
                                    text = selectedPlan.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                haptics.buttonPress()
                                checkoutPreviewPlan = selectedPlan
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            val ctaLabel = when (selectedPlan.id) {
                                PremiumPlanId.MONTHLY -> "Start Monthly · ₹49 First Month"
                                PremiumPlanId.ANNUAL -> "Unlock Annual · ₹299/year"
                                PremiumPlanId.LIFETIME -> "Get Lifetime · ₹499 One-Time"
                            }
                            Text(
                                text = ctaLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptics.buttonPress()
                                onOpenRanksAndRewards()
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Or earn free passes in Ranks & Rewards",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // 5. Everything Included Breakdown
            item(key = "included_features") {
                ExecutingCard(customPadding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Everything Included",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        val icons = listOf(
                            Icons.Outlined.Layers,
                            Icons.Outlined.Widgets,
                            Icons.Outlined.CloudSync,
                            Icons.Outlined.Verified
                        )
                        PremiumPlanCatalog.includedFeatures.forEachIndexed { idx, (title, detail) ->
                            if (idx > 0) ExecutingHairlineDivider()
                            FeatureRow(
                                icon = icons.getOrElse(idx) { Icons.Outlined.Check },
                                title = title,
                                detail = detail
                            )
                        }
                    }
                }
            }
        }
    }

    checkoutPreviewPlan?.let { plan ->
        AlertDialog(
            onDismissRequest = { checkoutPreviewPlan = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = colors.surfaceElevated,
            title = {
                Text(
                    text = "Executing ${plan.title} Plan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = plan.headlineSummary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent
                    )
                    Text(
                        text = "Google Play Billing checkout connects once Play Console SKU verification is live on release builds. No local unverified charges are made in preview builds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { checkoutPreviewPlan = null }) {
                    Text("Got it", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HeroPillBadge(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.11f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}

@Composable
private fun PremiumPlanOptionCard(
    plan: PremiumPlanOption,
    selected: Boolean,
    reduceMotion: Boolean,
    glassAlpha: Float,
    onSelect: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(if (reduceMotion) 0 else 160),
        label = "planBorderWidth"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.border.copy(alpha = 0.72f),
        animationSpec = tween(if (reduceMotion) 0 else 160),
        label = "planBorderColor"
    )
    val bgColor = if (selected) {
        colors.accentSoft.copy(alpha = if (colors.isDark) 0.24f else 0.48f)
    } else {
        colors.surfaceElevated.copy(alpha = glassAlpha)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (selected) colors.accent else Color.Transparent)
                            .border(
                                width = if (selected) 0.dp else 1.6.dp,
                                color = if (selected) Color.Transparent else colors.textTertiary,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = colors.onAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        ),
                        color = colors.textPrimary
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (plan.isRecommended) colors.accent else colors.accentSoft
                    ) {
                        Text(
                            text = plan.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = if (plan.isRecommended) colors.onAccent else colors.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    plan.strikethroughPrice?.let { strike ->
                        Text(
                            text = strike,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = colors.textTertiary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = plan.heroPrice,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp
                        ),
                        color = if (selected) colors.accent else colors.textPrimary
                    )
                    Text(
                        text = plan.billingUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }

            Text(
                text = plan.headlineSummary,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = plan.billingDetail,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    detail: String
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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

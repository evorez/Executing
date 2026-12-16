package com.evorez.executing.ui.screens.rewards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.domain.engine.DisciplineRank
import com.evorez.executing.domain.engine.DisciplineRankingState
import com.evorez.executing.domain.engine.EntitlementState
import com.evorez.executing.domain.engine.ExecutionStreakSummary
import com.evorez.executing.domain.engine.ResolvedRewardItem
import com.evorez.executing.domain.engine.RewardsEngineSnapshot
import com.evorez.executing.domain.model.RewardLifecycleStatus
import com.evorez.executing.domain.model.RewardType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.DisciplineBadgePalette
import com.evorez.executing.ui.components.DisciplineRankBadge
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.SectionHeader
import com.evorez.executing.ui.theme.ExecutingTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun RanksAndRewardsScreen(
    executionStreak: ExecutionStreakSummary,
    rankingState: DisciplineRankingState,
    rewardsSnapshot: RewardsEngineSnapshot,
    entitlementState: EntitlementState,
    onBack: () -> Unit,
    onClaimReward: (String) -> Unit,
    onOpenPremiumPlans: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current

    val currentRank = rankingState.highestEarnedRank
    val badgeColors = DisciplineBadgePalette.colorsFor(currentRank)
    val hasMaxAura = rewardsSnapshot.hasMaxAuraHolderCosmetic

    var milestoneRewardsExpanded by rememberSaveable { mutableStateOf(false) }
    var allRanksExpanded by rememberSaveable { mutableStateOf(false) }

    val unlockedRewardsCount = rewardsSnapshot.items.count {
        it.record.status != RewardLifecycleStatus.LOCKED
    }
    val unlockedRanksCount = rankingState.milestoneHistory.count { it.isUnlocked }

    val historyItems = rewardsSnapshot.items.filter { item ->
        item.record.status in setOf(
            RewardLifecycleStatus.COMPLETED,
            RewardLifecycleStatus.ACTIVE,
            RewardLifecycleStatus.PENDING_VERIFICATION,
            RewardLifecycleStatus.EXPIRED
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Ranks & Rewards",
            onBack = onBack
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
            // 1. Current Earned Rank, Streaks, Live Progress & Max Aura Holder Hero
            item(key = "rank_hero") {
                val heroBg = if (hasMaxAura) {
                    Brush.linearGradient(listOf(Color(0xFF0D0F16), Color(0xFF19140B)))
                } else {
                    Brush.verticalGradient(listOf(colors.surface, colors.surface))
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (hasMaxAura) 1.5.dp else 1.dp,
                        color = if (hasMaxAura) badgeColors.highlight.copy(alpha = 0.85f) else colors.borderSubtle
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(heroBg)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DisciplineRankBadge(
                                rank = currentRank,
                                size = 80.dp,
                                unlocked = currentRank != DisciplineRank.UNRANKED,
                                liteMode = resolved.liteMode,
                                reduceMotion = reduceMotion
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (hasMaxAura) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(0xFF3A2C0A),
                                        border = BorderStroke(1.dp, Color(0xFFFBBF24))
                                    ) {
                                        Text(
                                            text = "MAX AURA HOLDER",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 1.sp
                                            ),
                                            color = Color(0xFFFEF3C7),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (currentRank == DisciplineRank.UNRANKED) {
                                        "UNRANKED"
                                    } else {
                                        "RANK ${currentRank.romanNumeral} · ${currentRank.title}"
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (hasMaxAura) Color(0xFFF8FAFC) else colors.textPrimary
                                )
                                Text(
                                    text = currentRank.badgeTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = badgeColors.primary
                                )
                                rankingState.rankUnlockDateIso?.let { unlockedIso ->
                                    Text(
                                        text = "Earned on $unlockedIso",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasMaxAura) Color(0xFFCBD5E1) else colors.textSecondary
                                    )
                                }
                            }
                        }

                        // Execution Streaks Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                label = "Current Streak",
                                value = "${executionStreak.currentExecutionStreak}d",
                                subColor = if (hasMaxAura) Color(0xFF94A3B8) else colors.textSecondary,
                                valColor = if (hasMaxAura) Color(0xFFF8FAFC) else colors.textPrimary,
                                cardBg = if (hasMaxAura) Color(0xFF151922) else colors.surface,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = "Longest Streak",
                                value = "${executionStreak.longestExecutionStreak}d",
                                subColor = if (hasMaxAura) Color(0xFF94A3B8) else colors.textSecondary,
                                valColor = if (hasMaxAura) Color(0xFFF8FAFC) else colors.textPrimary,
                                cardBg = if (hasMaxAura) Color(0xFF151922) else colors.surface,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = "Genuine Days",
                                value = "${rankingState.totalGenuineQualifyingDays}",
                                subColor = if (hasMaxAura) Color(0xFF94A3B8) else colors.textSecondary,
                                valColor = if (hasMaxAura) Color(0xFFF8FAFC) else colors.textPrimary,
                                cardBg = if (hasMaxAura) Color(0xFF151922) else colors.surface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Live Milestone Progress
                        val nextRank = rankingState.nextRank
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (nextRank != null) {
                                        "Next: ${nextRank.romanNumeral} · ${nextRank.title} (${nextRank.requiredDays}d)"
                                    } else {
                                        "Maximum Discipline Rank Achieved"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (hasMaxAura) Color(0xFFF1F5F9) else colors.textPrimary
                                )
                                Text(
                                    text = if (nextRank != null) {
                                        "${rankingState.daysRemainingToNextRank}d left"
                                    } else {
                                        "100%"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColors.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { rankingState.progressToNextRank.coerceIn(0f, 1f) },
                                color = badgeColors.primary,
                                trackColor = if (hasMaxAura) Color(0xFF272D3D) else colors.borderSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }

            // 2. Active Premium Reward Validity & Entitlement Status (Honest, Zero Fake Activation)
            item(key = "entitlement_status") {
                SectionHeader("Entitlement & Active Validity")
                ExecutingCard(modifier = Modifier.padding(top = 6.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Access Tier",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Text(
                                text = if (entitlementState.isLifetime) {
                                    "${entitlementState.effectiveTier.displayName} (Lifetime)"
                                } else {
                                    entitlementState.effectiveTier.displayName
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                        val activeTemp = rewardsSnapshot.activeTemporaryReward
                        val expiryMillis = entitlementState.activeTemporaryRewardExpiresAtMillis
                            ?: activeTemp?.record?.expiresAtMillis
                        if (activeTemp != null && expiryMillis != null) {
                            Text(
                                text = "Active Reward: ${activeTemp.definition.title} · Valid until ${formatEpochDate(expiryMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.accent
                            )
                        } else {
                            Text(
                                text = if (rewardsSnapshot.pendingVerificationCount > 0) {
                                    "Temporary Premium claim is awaiting server verification. No unverified Premium is active."
                                } else {
                                    "No active temporary Premium pass."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    onOpenPremiumPlans()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "View Premium Plans",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "₹49 first month · ₹499/year · ₹799 lifetime",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open Premium Plans",
                                    tint = colors.accent
                                )
                            }
                        }
                    }
                }
            }

            // 3. Compact Collapsible Milestone Rewards Section
            item(key = "available_rewards") {
                val rewardsSubtitle = buildString {
                    if (rewardsSnapshot.claimableRewardsCount > 0) {
                        append("${rewardsSnapshot.claimableRewardsCount} claimable · ")
                    }
                    append("$unlockedRewardsCount/${rewardsSnapshot.items.size} unlocked")
                }
                CollapsibleSectionCard(
                    title = "Milestone Rewards",
                    subtitle = rewardsSubtitle,
                    expanded = milestoneRewardsExpanded,
                    reduceMotion = reduceMotion,
                    hasIndicatorDot = rewardsSnapshot.claimableRewardsCount > 0,
                    onToggle = {
                        haptics.buttonPress()
                        milestoneRewardsExpanded = !milestoneRewardsExpanded
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rewardsSnapshot.items.forEachIndexed { index, item ->
                            if (index > 0) {
                                ExecutingHairlineDivider()
                            }
                            CompactRewardRow(
                                item = item,
                                onClaim = {
                                    haptics.buttonPress()
                                    onClaimReward(item.definition.rewardId)
                                }
                            )
                        }
                    }
                }
            }

            // 4. Compact Collapsible All 8 Official Ranks Section
            item(key = "all_ranks_section") {
                CollapsibleSectionCard(
                    title = "All Eight Discipline Ranks",
                    subtitle = "$unlockedRanksCount/${rankingState.milestoneHistory.size} ranks unlocked",
                    expanded = allRanksExpanded,
                    reduceMotion = reduceMotion,
                    hasIndicatorDot = false,
                    onToggle = {
                        haptics.buttonPress()
                        allRanksExpanded = !allRanksExpanded
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rankingState.milestoneHistory.forEachIndexed { index, entry ->
                            if (index > 0) {
                                ExecutingHairlineDivider()
                            }
                            val rankColors = DisciplineBadgePalette.colorsFor(entry.rank)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DisciplineRankBadge(
                                    rank = entry.rank,
                                    size = 38.dp,
                                    unlocked = entry.isUnlocked,
                                    liteMode = resolved.liteMode,
                                    reduceMotion = reduceMotion
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "${entry.rank.romanNumeral} · ${entry.rank.title}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${entry.requiredDays}d · ${entry.rank.badgeTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (entry.isUnlocked) rankColors.secondary else colors.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (entry.isUnlocked) rankColors.primary else colors.borderSubtle
                                    )
                                ) {
                                    Text(
                                        text = if (entry.isUnlocked) {
                                            entry.unlockDateIso ?: "Unlocked"
                                        } else {
                                            "${entry.daysRemaining}d left"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (entry.isUnlocked) rankColors.primary else colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Claimed & Expired Reward History
            item(key = "reward_history") {
                SectionHeader("Reward History")
                ExecutingCard(modifier = Modifier.padding(top = 6.dp)) {
                    if (historyItems.isEmpty()) {
                        Text(
                            text = "No unlocked, claimed, or expired reward history yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            historyItems.forEach { item ->
                                val statusLabel = statusDisplayLabel(item.record.status)
                                val timestampNote = when {
                                    item.record.expiresAtMillis != null && item.record.status == RewardLifecycleStatus.EXPIRED ->
                                        "Expired ${formatEpochDate(item.record.expiresAtMillis)}"
                                    item.record.expiresAtMillis != null && item.record.status == RewardLifecycleStatus.ACTIVE ->
                                        "Expires ${formatEpochDate(item.record.expiresAtMillis)}"
                                    item.record.claimedAtMillis != null ->
                                        "Claimed ${formatEpochDate(item.record.claimedAtMillis)}"
                                    item.record.earnedAtMillis != null ->
                                        "Earned ${formatEpochDate(item.record.earnedAtMillis)}"
                                    else -> ""
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.definition.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        if (timestampNote.isNotEmpty()) {
                                            Text(
                                                text = timestampNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textSecondary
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
private fun StatTile(
    label: String,
    value: String,
    subColor: Color,
    valColor: Color,
    cardBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = valColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = subColor
            )
        }
    }
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    reduceMotion: Boolean,
    hasIndicatorDot: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = ExecutingTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200),
        label = "chevronRotation"
    )

    ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics {
                        contentDescription = if (expanded) {
                            "Collapse $title"
                        } else {
                            "Expand $title"
                        }
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        if (hasIndicatorDot) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF59E0B))
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = colors.textPrimary,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reduceMotion) EnterTransition.None else expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = if (reduceMotion) ExitTransition.None else shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CompactRewardRow(
    item: ResolvedRewardItem,
    onClaim: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val status = item.record.status
    val statusLabel = statusDisplayLabel(status)
    val rankColors = item.definition.relatedRank?.let { DisciplineBadgePalette.colorsFor(it) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.definition.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = item.definition.description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Text(
                text = "${item.definition.requiredDays}D Milestone · $statusLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = rankColors?.primary ?: colors.textSecondary
            )
        }

        if (item.definition.rewardType == RewardType.TEMPORARY_PREMIUM &&
            status == RewardLifecycleStatus.CLAIMABLE
        ) {
            Button(
                onClick = onClaim,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = rankColors?.primary ?: colors.accent,
                    contentColor = Color(0xFF0A0C10)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Claim", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        } else {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun statusDisplayLabel(status: RewardLifecycleStatus): String = when (status) {
    RewardLifecycleStatus.LOCKED -> "Locked"
    RewardLifecycleStatus.EARNED -> "Preserved"
    RewardLifecycleStatus.CLAIMABLE -> "Claimable"
    RewardLifecycleStatus.PENDING_VERIFICATION -> "Pending Verification"
    RewardLifecycleStatus.ACTIVE -> "Active"
    RewardLifecycleStatus.EXPIRED -> "Expired"
    RewardLifecycleStatus.COMPLETED -> "Unlocked"
}

private val rewardDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault())

private fun formatEpochDate(epochMillis: Long): String =
    rewardDateFormatter.format(Instant.ofEpochMilli(epochMillis))

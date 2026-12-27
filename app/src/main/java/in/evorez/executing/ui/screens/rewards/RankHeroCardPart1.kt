package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.ui.components.DisciplineBadgePalette
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.theme.ExecutingTheme

internal fun VaultSectionHeader(
    title: String,
    subtitle: String
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Composable
internal fun RankHeroCard(
    executionStreak: ExecutionStreakSummary,
    rankingState: DisciplineRankingState,
    hasMaxAura: Boolean,
    featuredBadgeRank: DisciplineRank?,
    nextRewardPreview: String?,
    liteMode: Boolean,
    reduceMotion: Boolean,
    onOpenStreakDetails: () -> Unit,
    onShareCard: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val currentRank = rankingState.highestEarnedRank
    val badgeColors = DisciplineBadgePalette.colorsFor(currentRank)
    val heroTint = if (currentRank == DisciplineRank.UNRANKED) {
        colors.surface
    } else {
        badgeColors.secondary.copy(alpha = if (colors.isDark) 0.34f else 0.14f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(
            width = if (hasMaxAura) 1.4.dp else 1.dp,
            color = if (hasMaxAura) badgeColors.highlight.copy(alpha = 0.72f) else colors.borderSubtle
        ),
        shadowElevation = if (liteMode) 0.dp else 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(heroTint, colors.surface)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DisciplineRankBadge(
                rank = currentRank,
                size = 144.dp,
                unlocked = currentRank != DisciplineRank.UNRANKED,
                liteMode = liteMode,
                reduceMotion = reduceMotion,
                showMaxAuraEffect = hasMaxAura && currentRank.hasExclusiveAura,
                showLockIndicator = false
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (currentRank == DisciplineRank.UNRANKED) {
                        "CURRENT RANK"
                    } else {
                        "RANK ${currentRank.romanNumeral}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    ),
                    color = badgeColors.primary
                )
                Text(
                    text = currentRank.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (currentRank == DisciplineRank.UNRANKED) {
                        "7 genuine days for Initiate"
                    } else {
                        "${currentRank.requiredDays}d milestone"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (featuredBadgeRank != null && featuredBadgeRank != currentRank) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DisciplineRankBadge(
                                rank = featuredBadgeRank,
                                size = 18.dp,
                                unlocked = true,
                                liteMode = true
                            )
                            Text(
                                text = "Featured: ${featuredBadgeRank.title}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Core 3 Metrics: Execution Streak, Best Genuine Streak, Genuine Qualifying Days
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatBox(
                    label = "Current Streak",
                    value = "${executionStreak.currentExecutionStreak}d",
                    modifier = Modifier.weight(1f)
                )
                HeroStatBox(
                    label = "Best Genuine",
                    value = "${rankingState.longestGenuineStreak}d",
                    modifier = Modifier.weight(1f)
                )
                HeroStatBox(
                    label = "Genuine Days",
                    value = "${rankingState.totalGenuineQualifyingDays}d",
                    modifier = Modifier.weight(1f)
                )
            }

            // Next Milestone Progress + Upcoming Reward
            val next = rankingState.nextRank
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (next != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Next: ${next.romanNumeral} · ${next.title} (${next.requiredDays}d)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${rankingState.daysRemainingToNextRank}d left",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { rankingState.progressToNextRank.coerceIn(0f, 1f) },
                            color = badgeColors.primary,
                            trackColor = colors.borderSubtle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        if (!nextRewardPreview.isNullOrBlank()) {
                            Text(
                                text = "Upcoming reward: $nextRewardPreview",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(stringResource(R.string.ui_all_8_discipline_milestones_unlocked),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = badgeColors.primary
                        )
                        Text(stringResource(R.string.ui_you_hold_the_executor_title_and_exclusive_max_aura_status),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Hero Action Row: Streak Details & Share Achievement Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenStreakDetails,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ui_streak_details), color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onShareCard,
                    enabled = currentRank != DisciplineRank.UNRANKED,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (currentRank == DisciplineRank.UNRANKED) Icons.Rounded.Lock else Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentRank == DisciplineRank.UNRANKED) "Earn 7d to Share" else "Share Card",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun HeroStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun RanksHubTabBar(
    activeTab: RanksHubTab,
    claimableCount: Int,
    onSelectTab: (RanksHubTab) -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RanksHubTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) colors.surface else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, colors.borderSubtle) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { onSelectTab(tab) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) colors.textPrimary else colors.textSecondary
                        )
                        if (tab == RanksHubTab.VAULT && claimableCount > 0) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF59E0B))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MilestoneJourneyHeader(
    rankingState: DisciplineRankingState,
    onJumpToCurrent: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.ui_milestone_journey),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = when {
                    rankingState.totalGenuineQualifyingDays == 0 ->
                        "7 genuine days for Initiate"
                    rankingState.nextRank == null ->
                        "All 8 ranks unlocked"
                    else ->
                        "${rankingState.unlockedBadges.size}/8 unlocked"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button) { onJumpToCurrent() }
        ) {
            Text(
                text = if (rankingState.nextRank != null) "Next Milestone" else "Current Rank",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
internal fun MilestoneJourneyNodeRow(
    rank: DisciplineRank,
    isUnlocked: Boolean,
    unlockDateIso: String?,
    isNextMilestone: Boolean,
    isCurrentHighest: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    prevUnlocked: Boolean,
    totalGenuineDays: Int,
    liteMode: Boolean,
    reduceMotion: Boolean,
    onInspect: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val badgeColors = DisciplineBadgePalette.colorsFor(rank)
    val remainingDays = (rank.requiredDays - totalGenuineDays).coerceAtLeast(0)
    val nodeProgress = (totalGenuineDays.toFloat() / rank.requiredDays.coerceAtLeast(1)).coerceIn(0f, 1f)
    val cardTopTint = badgeColors.secondary.copy(
        alpha = when {
            isCurrentHighest || isNextMilestone -> if (colors.isDark) 0.28f else 0.11f
            isUnlocked -> if (colors.isDark) 0.18f else 0.07f
            else -> if (colors.isDark) 0.10f else 0.04f
        }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Connected vertical timeline rail
        Column(
            modifier = Modifier.width(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(34.dp)
                    .background(
                        when {
                            isFirst -> Color.Transparent
                            prevUnlocked && isUnlocked -> badgeColors.primary
                            prevUnlocked && isNextMilestone -> badgeColors.primary.copy(alpha = 0.65f)
                            else -> colors.borderSubtle
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isUnlocked -> badgeColors.primary
                            isNextMilestone -> colors.accent
                            else -> colors.surfaceElevated
                        }
                    )
                    .border(
                        width = 2.dp,
                        color = when {
                            isUnlocked -> badgeColors.highlight
                            isNextMilestone -> colors.accent
                            else -> badgeColors.primary.copy(alpha = 0.45f)
                        },
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(34.dp)
                    .background(
                        when {
                            isLast -> Color.Transparent
                            isUnlocked -> badgeColors.primary.copy(alpha = 0.70f)
                            else -> colors.borderSubtle
                        }
                    )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = BorderStroke(
                width = if (isNextMilestone || isCurrentHighest) 1.5.dp else 1.dp,
                color = when {
                    isNextMilestone -> colors.accent
                    isCurrentHighest -> badgeColors.primary
                    isUnlocked -> badgeColors.primary.copy(alpha = 0.50f)
                    else -> badgeColors.primary.copy(alpha = 0.22f)
                }
            ),
            shadowElevation = if (liteMode) 0.dp else 1.dp,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onInspect
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(cardTopTint, colors.surface)
                        )
                    )
            ) {
                val badgeShowcaseSize = if (maxWidth < 310.dp) 76.dp else 86.dp
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DisciplineRankBadge(
                        rank = rank,
                        size = badgeShowcaseSize,
                        unlocked = isUnlocked,
                        liteMode = liteMode,
                        reduceMotion = reduceMotion,
                        showMaxAuraEffect = isUnlocked && rank.hasExclusiveAura
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${rank.romanNumeral} · ${rank.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isNextMilestone) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.accent.copy(alpha = 0.16f)
                                ) {
                                    Text(stringResource(R.string.ui_next),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = colors.accent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (isCurrentHighest) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeColors.primary.copy(alpha = 0.18f)
                                ) {
                                    Text(stringResource(R.string.ui_current),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = badgeColors.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (isUnlocked) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeColors.primary.copy(alpha = 0.12f)
                                ) {
                                    Text(stringResource(R.string.ui_earned),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = badgeColors.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = rank.badgeTitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isNextMilestone) {
                            LinearProgressIndicator(
                                progress = { nodeProgress },
                                color = badgeColors.primary,
                                trackColor = colors.borderSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }

                        Text(
                            text = when {
                                isUnlocked -> "${rank.requiredDays}d milestone · ${unlockDateIso.orEmpty()}"
                                else -> "Requires ${rank.requiredDays} genuine days · $remainingDays left"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isUnlocked) badgeColors.primary else colors.textSecondary
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.a11y_inspect_milestone),
                        tint = colors.textTertiary
                    )
                }
            }
        }
    }
}

@Composable
internal fun EntitlementVaultSummaryStrip(
    entitlementState: EntitlementState,
    onOpenPremiumPlans: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Access Tier: ${entitlementState.effectiveTier.displayName}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = if (entitlementState.effectiveTier == AccessTier.FREE) {
                        "Milestone passes activate here when earned."
                    } else {
                        "Active entitlement verified on this device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            TextButton(onClick = onOpenPremiumPlans) {
                Text(stringResource(R.string.ui_plans), color = colors.accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun VerificationNoticeBanner(message: String) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (colors.isDark) Color(0xFF2D210B) else Color(0xFFFEF3C7),
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary
            )
        }
    }
}

@Composable

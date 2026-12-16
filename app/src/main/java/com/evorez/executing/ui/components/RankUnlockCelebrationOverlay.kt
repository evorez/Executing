package com.evorez.executing.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.domain.engine.DisciplineRank
import com.evorez.executing.domain.engine.MilestoneRewardDefinition
import com.evorez.executing.domain.engine.RewardRegistry
import com.evorez.executing.domain.model.RewardType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics

data class RankCelebrationDisplayModel(
    val rank: DisciplineRank,
    val headerLabel: String,
    val milestoneLabel: String,
    val earnedRewards: List<MilestoneRewardDefinition>
) {
    companion object {
        fun from(rank: DisciplineRank): RankCelebrationDisplayModel {
            return RankCelebrationDisplayModel(
                rank = rank,
                headerLabel = "RANK ${rank.romanNumeral} · ${rank.title}",
                milestoneLabel = "${rank.requiredDays}-Day Genuine Execution Milestone",
                earnedRewards = RewardRegistry.rewardsForMilestone(rank.id)
            )
        }
    }
}

@Composable
fun RankUnlockCelebrationOverlay(
    unlockedRank: DisciplineRank?,
    liteMode: Boolean,
    reducedMotion: Boolean,
    onContinue: () -> Unit,
    onViewReward: () -> Unit
) {
    val activeEdition = com.evorez.executing.ui.theme.ExecutingTheme.settings.appEdition
    val isVanguard = activeEdition == com.evorez.executing.domain.model.AppEdition.VANGUARD
    val isIronRealm = activeEdition == com.evorez.executing.domain.model.AppEdition.IRON_REALM
    val isDarkTheme = com.evorez.executing.ui.theme.ExecutingTheme.colors.isDark
    val haptics = LocalExecutingHaptics.current
    LaunchedEffect(unlockedRank) {
        if (unlockedRank != null) {
            if (isVanguard || isIronRealm) haptics.celebration() else haptics.habitComplete()
        }
    }

    AnimatedVisibility(
        visible = unlockedRank != null,
        enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260)),
        exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(180))
    ) {
        val rank = unlockedRank ?: return@AnimatedVisibility
        val model = RankCelebrationDisplayModel.from(rank)
        val palette = DisciplineBadgePalette.colorsFor(rank)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onContinue
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(
                    when {
                        isVanguard -> 18.dp
                        isIronRealm -> 16.dp
                        else -> 26.dp
                    }
                ),
                color = when {
                    isVanguard && isDarkTheme -> Color(0xFF16203B)
                    isVanguard -> Color(0xFFFFFCF6)
                    isIronRealm && isDarkTheme -> Color(0xFF151821)
                    isIronRealm -> Color(0xFFFAF4E6)
                    else -> Color(0xFF0E1118)
                },
                border = BorderStroke(
                    width = if (isVanguard || isIronRealm) 2.dp else 1.25.dp,
                    color = when {
                        isVanguard && isDarkTheme -> Color(0xFF3E5283)
                        isVanguard -> Color(0xFF10182E)
                        isIronRealm -> Color(0xFFD4A74A)
                        else -> palette.highlight.copy(alpha = 0.72f)
                    }
                ),
                shadowElevation = if (liteMode) 0.dp else 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "RANK UNLOCKED",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        ),
                        color = palette.primary
                    )

                    DisciplineRankBadge(
                        rank = rank,
                        size = 88.dp,
                        unlocked = true,
                        liteMode = liteMode,
                        reduceMotion = reducedMotion
                    )

                    val onCardPrimary = if (isVanguard && !isDarkVanguard) Color(0xFF10182E) else Color(0xFFF8FAFC)
                    val onCardSecondary = if (isVanguard && !isDarkVanguard) Color(0xFF475569) else Color(0xFFCBD5E1)
                    val innerCardBg = when {
                        isVanguard && isDarkVanguard -> Color(0xFF1E2B4D)
                        isVanguard -> Color(0xFFF6EFE0)
                        else -> Color(0xFF161B26)
                    }
                    val innerCardBorder = when {
                        isVanguard && isDarkVanguard -> Color(0xFF3E5283)
                        isVanguard -> Color(0xFF10182E)
                        else -> Color(0xFF263044)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = model.headerLabel,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = onCardPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = model.milestoneLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = onCardSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (model.earnedRewards.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = innerCardBg,
                            border = BorderStroke(if (isVanguard) 1.5.dp else 1.dp, innerCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "EARNED REWARDS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp
                                    ),
                                    color = if (isVanguard && !isDarkVanguard) Color(0xFFD9262E) else palette.primary
                                )
                                model.earnedRewards.forEach { reward ->
                                    val tag = when (reward.rewardType) {
                                        RewardType.BADGE -> "Badge"
                                        RewardType.TEMPORARY_PREMIUM -> "Claimable"
                                        RewardType.PERMANENT_COSMETIC -> "Exclusive"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = reward.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = onCardPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = palette.secondary
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.buttonPress()
                                onContinue()
                            },
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Continue", color = Color(0xFFE2E8F0), fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                haptics.buttonPress()
                                onViewReward()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = Color(0xFF090B10)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("View Reward", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

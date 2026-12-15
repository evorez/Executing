package com.evorez.executing.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.domain.engine.DisciplineRank
import com.evorez.executing.domain.engine.DisciplineRankingState
import com.evorez.executing.domain.engine.RewardsEngineSnapshot
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.theme.ExecutingTheme

data class RankHeaderDisplayModel(
    val rank: DisciplineRank,
    val isUnranked: Boolean,
    val label: String,
    val hasClaimableReward: Boolean,
    val hasMaxAuraHolder: Boolean
) {
    companion object {
        fun from(
            rankingState: DisciplineRankingState,
            rewardsSnapshot: RewardsEngineSnapshot
        ): RankHeaderDisplayModel {
            val rank = rankingState.highestEarnedRank
            val isUnranked = rank == DisciplineRank.UNRANKED
            val label = if (isUnranked) {
                "UNRANKED"
            } else {
                "${rank.romanNumeral} · ${rank.title}"
            }
            return RankHeaderDisplayModel(
                rank = rank,
                isUnranked = isUnranked,
                label = label,
                hasClaimableReward = rewardsSnapshot.claimableRewardsCount > 0,
                hasMaxAuraHolder = rewardsSnapshot.hasMaxAuraHolderCosmetic
            )
        }
    }
}

/**
 * Theme-independent, horizontally centered Home header rank badge pill.
 * Uses [DisciplineBadgePalette] so badge artwork and colors remain invariant
 * across all Special Editions, accent overrides, and Color Vibrancy levels.
 */
@Composable
fun HomeRankHeaderBadge(
    rankingState: DisciplineRankingState,
    rewardsSnapshot: RewardsEngineSnapshot,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion
) {
    val haptics = LocalExecutingHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val model = RankHeaderDisplayModel.from(rankingState, rewardsSnapshot)
    val badgeColors = DisciplineBadgePalette.colorsFor(model.rank)

    val containerBg = when {
        model.hasMaxAuraHolder -> Color(0xFF0E1016)
        isDark -> Color(0xFF141821)
        else -> Color(0xFFF6F7FB)
    }
    val containerBorder = when {
        model.hasMaxAuraHolder -> badgeColors.highlight.copy(alpha = 0.85f)
        model.isUnranked -> if (isDark) Color(0xFF2B3242) else Color(0xFFD5DCE8)
        else -> badgeColors.primary.copy(alpha = 0.72f)
    }
    val labelColor = when {
        model.hasMaxAuraHolder -> Color(0xFFFEF3C7)
        model.isUnranked -> if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
        isDark -> Color(0xFFF8FAFC)
        else -> Color(0xFF0F172A)
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = containerBg,
            border = BorderStroke(1.dp, containerBorder),
            shadowElevation = if (liteMode) 0.dp else 2.dp,
            modifier = Modifier
                .pressScale(interactionSource = interactionSource, enabled = !reduceMotion)
                .clip(RoundedCornerShape(999.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button
                ) {
                    haptics.buttonPress()
                    onClick()
                }
                .semantics {
                    contentDescription = if (model.isUnranked) {
                        "Rank badge Unranked. Tap to open Ranks and Rewards"
                    } else {
                        "Rank badge ${model.rank.romanNumeral} ${model.rank.title}. Tap to open Ranks and Rewards"
                    }
                }
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DisciplineRankBadge(
                    rank = model.rank,
                    size = 24.dp,
                    unlocked = !model.isUnranked,
                    liteMode = liteMode,
                    reduceMotion = reduceMotion
                )

                Text(
                    text = model.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (model.hasClaimableReward) {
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

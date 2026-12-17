package `in`.evorez.executing.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingTheme

data class RankHeaderDisplayModel(
    val rank: DisciplineRank,
    val displayRank: DisciplineRank,
    val isUnranked: Boolean,
    val label: String,
    val hasClaimableReward: Boolean,
    val hasMaxAuraHolder: Boolean
) {
    companion object {
        fun from(
            rankingState: DisciplineRankingState,
            rewardsSnapshot: RewardsEngineSnapshot,
            featuredRank: DisciplineRank? = null
        ): RankHeaderDisplayModel {
            val rank = rankingState.highestEarnedRank
            val validFeatured = featuredRank?.takeIf { candidate ->
                candidate != DisciplineRank.UNRANKED &&
                    rankingState.unlockedBadges.any { it.rank == candidate }
            }
            val displayRank = validFeatured ?: rank
            val isUnranked = rank == DisciplineRank.UNRANKED
            val label = if (isUnranked) {
                "UNRANKED"
            } else {
                "${rank.romanNumeral} · ${rank.title}"
            }
            return RankHeaderDisplayModel(
                rank = rank,
                displayRank = displayRank,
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
    reduceMotion: Boolean = ExecutingTheme.reduceMotion,
    fillWidth: Boolean = true,
    featuredRank: DisciplineRank? = LocalPhase4Actions.current?.featuredBadgeRank
) {
    val haptics = LocalExecutingHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val model = RankHeaderDisplayModel.from(rankingState, rewardsSnapshot, featuredRank)
    val badgeColors = DisciplineBadgePalette.colorsFor(model.displayRank)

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

    Box(
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = containerBg,
                border = BorderStroke(1.dp, containerBorder),
                shadowElevation = if (liteMode) 0.dp else 2.dp,
                modifier = Modifier
                    .pressScale(interactionSource = interactionSource, enabled = !reduceMotion)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        role = Role.Button
                    ) {
                        haptics.buttonPress()
                        onClick()
                    }
                    .semantics {
                        contentDescription = when {
                            model.isUnranked ->
                                "Rank badge Unranked. Tap to open Ranks and Rewards"
                            model.displayRank != model.rank ->
                                "Featured badge ${model.displayRank.title}, Rank ${model.rank.romanNumeral} ${model.rank.title}. Tap to open Ranks and Rewards"
                            else ->
                                "Rank badge ${model.rank.romanNumeral} ${model.rank.title}. Tap to open Ranks and Rewards"
                        }
                    }
            ) {
                Box(
                    modifier = Modifier.padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DisciplineRankBadge(
                        rank = model.displayRank,
                        size = 28.dp,
                        unlocked = !model.isUnranked,
                        liteMode = liteMode,
                        reduceMotion = reduceMotion,
                        showMaxAuraEffect = model.hasMaxAuraHolder && model.displayRank.hasExclusiveAura
                    )
                }
            }

            if (model.hasClaimableReward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF59E0B))
                )
            }
        }
    }
}

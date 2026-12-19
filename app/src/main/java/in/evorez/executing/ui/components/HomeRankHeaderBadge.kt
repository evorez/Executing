package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
            featuredRank: DisciplineRank? = null,
            maxAuraEnabled: Boolean = true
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
                hasMaxAuraHolder = rewardsSnapshot.hasMaxAuraHolderCosmetic && maxAuraEnabled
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
    featuredRank: DisciplineRank? = LocalPhase4Actions.current?.featuredBadgeRank,
    maxAuraEnabled: Boolean = ExecutingTheme.settings.maxAuraEnabled
) {
    val haptics = LocalExecutingHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val model = RankHeaderDisplayModel.from(
        rankingState = rankingState,
        rewardsSnapshot = rewardsSnapshot,
        featuredRank = featuredRank,
        maxAuraEnabled = maxAuraEnabled
    )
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
                    modifier = Modifier.padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DisciplineRankBadge(
                        rank = model.displayRank,
                        size = 38.dp,
                        unlocked = !model.isUnranked,
                        liteMode = liteMode,
                        reduceMotion = reduceMotion,
                        showMaxAuraEffect = model.hasMaxAuraHolder && model.displayRank.hasExclusiveAura,
                        showLockIndicator = false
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

/**
 * Subtle Max Aura avatar frame used on Profile screens across all 6 editions when
 * the user has legitimately earned 365-day Max Aura AND enabled it.
 * Falls back cleanly to a static golden-platinum ring in Lite Mode / Reduced Motion.
 */
@Composable
fun MaxAuraAvatarFrame(
    enabled: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion,
    content: @Composable BoxScope.() -> Unit
) {
    if (!enabled) {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center, content = content)
        return
    }
    val animate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(
        enabled = enabled,
        reduceMotion = reduceMotion,
        liteMode = liteMode
    )
    val rotationDeg: Float
    if (animate) {
        val transition = rememberInfiniteTransition(label = "profileMaxAura")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "profileMaxAuraRotation"
        )
        rotationDeg = rot
    } else {
        rotationDeg = 0f
    }

    val outerSize = size + 10.dp
    Box(
        modifier = modifier.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(outerSize)) {
            val strokePx = 2.4.dp.toPx()
            rotate(degrees = rotationDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFBBF24),
                            Color(0xFFF8FAFC),
                            Color(0xFFF59E0B),
                            Color(0xFF94A3B8),
                            Color(0xFFFBBF24)
                        )
                    ),
                    radius = (this.size.minDimension - strokePx) / 2f,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * Profile featured-badge & highest-rank strip shared across all 6 editions' Profile screens.
 * Clearly separates any equipped featured badge from the user's actual highest earned rank.
 */
@Composable
fun ProfileFeaturedBadgeStrip(
    highestRank: DisciplineRank,
    featuredRank: DisciplineRank?,
    maxAuraActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val validFeatured = featuredRank?.takeIf { it != DisciplineRank.UNRANKED }
    val displayRank = validFeatured ?: highestRank
    val badgeColors = DisciplineBadgePalette.colorsFor(displayRank)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (maxAuraActive) Color(0xFF0E121B) else colors.surfaceElevated,
        border = BorderStroke(
            width = if (maxAuraActive) 1.3.dp else 1.dp,
            color = if (maxAuraActive) Color(0xFFFBBF24).copy(alpha = 0.72f) else colors.borderSubtle
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button) {
                haptics.buttonPress()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DisciplineRankBadge(
                rank = displayRank,
                size = 44.dp,
                unlocked = displayRank != DisciplineRank.UNRANKED,
                liteMode = liteMode,
                reduceMotion = reduceMotion,
                showMaxAuraEffect = maxAuraActive && (displayRank.hasExclusiveAura || highestRank.hasExclusiveAura),
                showLockIndicator = false
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        validFeatured != null && validFeatured != highestRank ->
                            "Featured: ${validFeatured.title}"
                        displayRank == DisciplineRank.UNRANKED ->
                            "Discipline Rank · Unranked"
                        else ->
                            "Rank ${displayRank.romanNumeral} · ${displayRank.title}"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (maxAuraActive) Color(0xFFF8FAFC) else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        validFeatured != null && validFeatured != highestRank ->
                            "Highest Rank: ${highestRank.romanNumeral} · ${highestRank.title}"
                        highestRank == DisciplineRank.UNRANKED ->
                            "Reach 7 genuine days to unlock Initiate"
                        maxAuraActive ->
                            "Max Aura Active · Tap to customize"
                        else ->
                            "${highestRank.badgeTitle} · Tap to manage badges"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (maxAuraActive) Color(0xFFFCD34D) else badgeColors.primary.takeIf { displayRank != DisciplineRank.UNRANKED } ?: colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

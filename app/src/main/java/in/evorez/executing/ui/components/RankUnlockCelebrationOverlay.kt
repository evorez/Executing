package `in`.evorez.executing.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.MilestoneRewardDefinition
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.cos
import kotlin.math.sin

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

@Immutable
private data class CelebrationSpark(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val useHighlight: Boolean
)

/**
 * Refined, restrained rank unlock celebration overlay (5G).
 * Features controlled spring badge reveal, single-pass shimmer sweep,
 * non-continuous restrained particle burst, optional haptics, queue indicator,
 * and full Lite Mode / Reduced Motion / instant tap-to-skip support.
 */
@Composable
fun RankUnlockCelebrationOverlay(
    unlockedRank: DisciplineRank?,
    liteMode: Boolean,
    reducedMotion: Boolean,
    onContinue: () -> Unit,
    onViewReward: () -> Unit,
    remainingQueuedCount: Int = 0
) {
    val haptics = LocalExecutingHaptics.current
    val policy = ExecutingTheme.motionPolicy
    val tokens = ExecutingMotionTokens.tokensFor(policy)
    val effectiveReduced = reducedMotion || policy.isOff
    val badgeScale = remember(unlockedRank) { Animatable(if (effectiveReduced) 1f else 0.78f) }
    val shimmerProgress = remember(unlockedRank) { Animatable(0f) }
    val burstProgress = remember(unlockedRank) { Animatable(0f) }

    val sparks = remember {
        (0 until 14).map { idx ->
            val deg = idx * (360f / 14f) + if (idx % 2 == 0) 8f else -6f
            CelebrationSpark(
                angleRad = Math.toRadians(deg.toDouble()).toFloat(),
                distanceFactor = 0.62f + (idx % 3) * 0.16f,
                radiusDp = if (idx % 3 == 0) 3.4f else 2.2f,
                useHighlight = idx % 2 == 0
            )
        }
    }

    LaunchedEffect(unlockedRank, liteMode, effectiveReduced, policy.allowParticles) {
        if (unlockedRank == null) return@LaunchedEffect
        if (!effectiveReduced) {
            haptics.habitComplete()
        }
        if (effectiveReduced) {
            badgeScale.snapTo(1f)
            shimmerProgress.snapTo(1f)
            burstProgress.snapTo(1f)
        } else {
            badgeScale.snapTo(0.78f)
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = ExecutingMotionTokens.bounceSpring(policy)
            )
            if (!liteMode && policy.allowParticles) {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = tokens.celebrationMs, easing = FastOutSlowInEasing)
                )
                shimmerProgress.snapTo(0f)
                shimmerProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = (tokens.celebrationMs * 0.8f).toInt().coerceAtLeast(200), easing = FastOutSlowInEasing)
                )
            } else {
                burstProgress.snapTo(1f)
                shimmerProgress.snapTo(1f)
            }
        }
    }

    AnimatedVisibility(
        visible = unlockedRank != null,
        enter = ExecutingMotionTokens.dialogEnter(policy),
        exit = ExecutingMotionTokens.dialogExit(policy)
    ) {
        val rank = unlockedRank ?: return@AnimatedVisibility
        val model = RankCelebrationDisplayModel.from(rank)
        val palette = DisciplineBadgePalette.colorsFor(rank)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onContinue
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0E1118),
                border = BorderStroke(
                    width = 1.25.dp,
                    color = palette.highlight.copy(alpha = 0.72f)
                ),
                shadowElevation = if (liteMode) 0.dp else 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Single-pass restrained metallic shimmer sweep
                    if (!liteMode && !reducedMotion && shimmerProgress.value in 0.01f..0.99f) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val t = shimmerProgress.value
                            val sweepX = size.width * (-0.35f + 1.7f * t)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        palette.highlight.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX - size.width * 0.25f, 0f),
                                    end = Offset(sweepX + size.width * 0.25f, size.height)
                                )
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RANK UNLOCKED",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.6.sp
                                ),
                                color = palette.primary
                            )
                            if (remainingQueuedCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.secondary
                                ) {
                                    Text(
                                        text = "+$remainingQueuedCount more",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.highlight,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Badge showcase + non-continuous burst
                        Box(
                            modifier = Modifier.size(164.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!liteMode && !reducedMotion && burstProgress.value in 0.01f..0.98f) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val p = burstProgress.value
                                    val alpha = (1f - p).coerceIn(0f, 1f) * 0.85f
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val maxRadius = size.minDimension * 0.48f
                                    sparks.forEach { spark ->
                                        val dist = maxRadius * (0.28f + 0.72f * p) * spark.distanceFactor
                                        val pos = Offset(
                                            center.x + cos(spark.angleRad) * dist,
                                            center.y + sin(spark.angleRad) * dist
                                        )
                                        drawCircle(
                                            color = (if (spark.useHighlight) palette.highlight else palette.primary)
                                                .copy(alpha = alpha),
                                            radius = spark.radiusDp.dp.toPx() * (1f - p * 0.45f),
                                            center = pos
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = badgeScale.value
                                    scaleY = badgeScale.value
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                DisciplineRankBadge(
                                    rank = rank,
                                    size = 136.dp,
                                    unlocked = true,
                                    liteMode = liteMode,
                                    reduceMotion = reducedMotion,
                                    showMaxAuraEffect = rank.hasExclusiveAura
                                )
                            }
                        }

                        val onCardPrimary = Color(0xFFF8FAFC)
                        val onCardSecondary = Color(0xFFCBD5E1)
                        val innerCardBg = Color(0xFF161B26)
                        val innerCardBorder = Color(0xFF263044)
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
                                text = rank.badgeTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.highlight,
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
                                border = BorderStroke(1.dp, innerCardBorder),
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
                                        color = palette.primary
                                    )
                                    model.earnedRewards.forEach { reward ->
                                        val tag = when (reward.rewardType) {
                                            RewardType.BADGE -> "Badge"
                                            RewardType.TEMPORARY_PREMIUM -> "Ready to Claim"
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
                                Text(
                                    text = if (remainingQueuedCount > 0) "Next" else "Continue",
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.SemiBold
                                )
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
                                Text("View Rewards", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

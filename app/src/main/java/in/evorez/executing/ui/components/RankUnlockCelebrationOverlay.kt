package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.PI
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
 * Tier-scaled, skippable rank unlock celebration overlay.
 * Scales visual choreography from Ranks I-III -> IV-VII -> unique Rank VIII The Executor,
 * while strictly honoring [ExecutingMotionPolicy], Reduced Motion, Lite Mode,
 * and instant tap-to-skip responsiveness.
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
    val effectiveReduced = reducedMotion || policy.isOff || policy.isTemporarilyThrottled
    val badgeScale = remember(unlockedRank) { Animatable(if (effectiveReduced) 1f else 0.72f) }
    val shimmerProgress = remember(unlockedRank) { Animatable(0f) }
    val burstProgress = remember(unlockedRank) { Animatable(0f) }

    val sparks = remember {
        (0 until 22).map { idx ->
            val deg = idx * (360f / 22f) + if (idx % 2 == 0) 6f else -5f
            CelebrationSpark(
                angleRad = Math.toRadians(deg.toDouble()).toFloat(),
                distanceFactor = 0.56f + (idx % 4) * 0.12f,
                radiusDp = if (idx % 3 == 0) 3.8f else 2.3f,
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
            badgeScale.snapTo(if (unlockedRank == DisciplineRank.THE_EXECUTOR) 0.64f else 0.76f)
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = ExecutingMotionTokens.bounceSpring(policy)
            )
            if (!liteMode && policy.allowParticles) {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = if (unlockedRank == DisciplineRank.THE_EXECUTOR) {
                            (tokens.celebrationMs * 1.25f).toInt().coerceAtLeast(420)
                        } else {
                            tokens.celebrationMs
                        },
                        easing = FastOutSlowInEasing
                    )
                )
                shimmerProgress.snapTo(0f)
                shimmerProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = (tokens.celebrationMs * 0.85f).toInt().coerceAtLeast(220),
                        easing = FastOutSlowInEasing
                    )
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
        val isExecutor = rank == DisciplineRank.THE_EXECUTOR
        val isHighTier = rank.ordinal >= DisciplineRank.ELITE.ordinal
        val sparkCount = when {
            isExecutor -> 22
            isHighTier -> 16
            else -> 10
        }
        val badgeSize = when {
            isExecutor -> 176.dp
            isHighTier -> 156.dp
            else -> 144.dp
        }
        val cardAtmosphere = if (isExecutor) {
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFF450A0A).copy(alpha = 0.65f),
                    Color(0xFF1B1206).copy(alpha = 0.50f),
                    Color(0xFF0A0D14)
                )
            )
        } else {
            Brush.radialGradient(
                colors = listOf(
                    palette.secondary.copy(alpha = 0.45f),
                    Color(0xFF0B0F18)
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isExecutor) 0.80f else 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onContinue
                )
                .padding(horizontal = 22.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF0A0D14),
                border = BorderStroke(
                    width = if (isExecutor) 1.6.dp else 1.25.dp,
                    color = if (isExecutor) Color(0xFFFBBF24).copy(alpha = 0.85f) else palette.highlight.copy(alpha = 0.72f)
                ),
                shadowElevation = if (liteMode) 0.dp else 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 410.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardAtmosphere)
                ) {
                    // Single-pass metallic shimmer sweep across the celebration card
                    if (!liteMode && !effectiveReduced && shimmerProgress.value in 0.01f..0.99f) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val t = shimmerProgress.value
                            val sweepX = size.width * (-0.35f + 1.7f * t)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        palette.highlight.copy(alpha = if (isExecutor) 0.22f else 0.14f),
                                        palette.highlight.copy(alpha = 0f)
                                    ),
                                    start = Offset(sweepX - size.width * 0.28f, 0f),
                                    end = Offset(sweepX + size.width * 0.28f, size.height)
                                )
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isExecutor) "LEGENDARY RANK UNLOCKED" else "RANK UNLOCKED",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp
                                ),
                                color = palette.primary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            haptics.buttonPress()
                                            onContinue()
                                        }
                                ) {
                                    Text(stringResource(R.string.ui_skip),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFCBD5E1),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Tier-scaled badge showcase + burst choreography
                        Box(
                            modifier = Modifier.size(badgeSize + 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!liteMode && !effectiveReduced && burstProgress.value in 0.01f..0.98f) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val p = burstProgress.value
                                    val alpha = (1f - p).coerceIn(0f, 1f) * 0.90f
                                    val maxRadius = size.minDimension * 0.49f

                                    // Expanding shockwave ring for high tiers & unique crimson+gold halo wave for Executor
                                    if (isHighTier) {
                                        drawCircle(
                                            color = (if (isExecutor) Color(0xFFEF4444) else palette.primary)
                                                .copy(alpha = alpha * 0.65f),
                                            radius = maxRadius * (0.35f + 0.65f * p),
                                            center = center,
                                            style = Stroke(width = 3.dp.toPx() * (1f - p * 0.6f))
                                        )
                                    }
                                    if (isExecutor) {
                                        val rayCount = 12
                                        for (rIdx in 0 until rayCount) {
                                            val rad = (rIdx * (360f / rayCount)) * (PI / 180.0)
                                            val rIn = maxRadius * (0.30f + 0.25f * p)
                                            val rOut = maxRadius * (0.65f + 0.35f * p)
                                            drawLine(
                                                color = Color(0xFFFBBF24).copy(alpha = alpha * 0.55f),
                                                start = Offset(
                                                    center.x + (cos(rad) * rIn).toFloat(),
                                                    center.y + (sin(rad) * rIn).toFloat()
                                                ),
                                                end = Offset(
                                                    center.x + (cos(rad) * rOut).toFloat(),
                                                    center.y + (sin(rad) * rOut).toFloat()
                                                ),
                                                strokeWidth = 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }

                                    for (i in 0 until sparkCount) {
                                        val spark = sparks[i]
                                        val dist = maxRadius * (0.28f + 0.72f * p) * spark.distanceFactor
                                        val pos = Offset(
                                            center.x + cos(spark.angleRad) * dist,
                                            center.y + sin(spark.angleRad) * dist
                                        )
                                        val sparkColor = when {
                                            isExecutor && !spark.useHighlight -> Color(0xFFEF4444)
                                            spark.useHighlight -> palette.highlight
                                            else -> palette.primary
                                        }
                                        drawCircle(
                                            color = sparkColor.copy(alpha = alpha),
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
                                    size = badgeSize,
                                    unlocked = true,
                                    liteMode = liteMode,
                                    reduceMotion = reducedMotion,
                                    showMaxAuraEffect = rank.hasExclusiveAura,
                                    detailTier = BadgeDetailTier.HERO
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
                                    Text(stringResource(R.string.ui_earned_rewards),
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
                                            RewardType.TEMPORARY_EDITION -> "${reward.durationHours}h Trial"
                                            RewardType.TEMPORARY_COSMETIC -> "Temporary Cosmetic"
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
                                Text(stringResource(R.string.ui_view_rewards), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

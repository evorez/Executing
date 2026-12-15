package com.evorez.executing.ui.rewards

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.domain.rewards.PetRewardsSnapshot
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.outwardGlassShadow
import com.evorez.executing.ui.components.pressScale
import com.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalTime

@Immutable
data class RewardsEntryState(
    val hasUnclaimedReward: Boolean = false,
    val onDiamondPositioned: (Offset) -> Unit = {},
    val onOpenRewards: () -> Unit = {}
)

val LocalRewardsEntryState = compositionLocalOf { RewardsEntryState() }

@Composable
fun TopCenterRewardsDiamondSlot(modifier: Modifier = Modifier) {
    val state = LocalRewardsEntryState.current
    RewardsDiamondEntry(
        hasUnclaimedReward = state.hasUnclaimedReward,
        onCenterChanged = state.onDiamondPositioned,
        onClick = state.onOpenRewards,
        modifier = modifier
    )
}

/**
 * Shimmering diamond button anchored at top-centre of Home across all editions.
 * Displays an accent indicator dot whenever an earned milestone reward is unclaimed.
 */
@Composable
fun RewardsDiamondEntry(
    hasUnclaimedReward: Boolean,
    onCenterChanged: (Offset) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val interactionSource = remember { MutableInteractionSource() }

    val shimmerPhase = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "diamondShimmer")
        val p by transition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "diamondSweep"
        )
        p
    } else {
        0.5f
    }

    val pulseAlpha = if (hasUnclaimedReward && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "rewardDotPulse")
        val a by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dotAlpha"
        )
        a
    } else {
        1f
    }

    val diamondPath = remember { Path() }

    Box(
        modifier = modifier
            .size(38.dp)
            .onGloballyPositioned { coords ->
                onCenterChanged(coords.boundsInRoot().center)
            }
            .pressScale(interactionSource, targetScale = 0.90f)
            .outwardGlassShadow(
                cornerRadius = 12.dp,
                elevation = if (colors.isDark) 6.dp else 5.dp,
                shadowColor = colors.accent.copy(alpha = if (colors.isDark) 0.34f else 0.22f)
            )
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (colors.isDark) {
                        listOf(
                            colors.surfaceElevated.copy(alpha = 0.86f),
                            colors.surfaceRecessed.copy(alpha = 0.92f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.94f),
                            colors.surfaceRecessed.copy(alpha = 0.84f)
                        )
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        colors.accent.copy(alpha = 0.55f),
                        colors.borderSubtle.copy(alpha = 0.7f)
                    )
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.buttonPress()
                onClick()
            }
            .semantics {
                contentDescription = if (hasUnclaimedReward) {
                    "Open Rewards and Pet Companion, unclaimed reward available"
                } else {
                    "Open Rewards and Pet Companion"
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            diamondPath.reset()
            diamondPath.moveTo(cx, h * 0.08f)
            diamondPath.lineTo(w * 0.88f, cy * 0.86f)
            diamondPath.lineTo(cx, h * 0.94f)
            diamondPath.lineTo(w * 0.12f, cy * 0.86f)
            diamondPath.close()

            clipPath(diamondPath) {
                drawPath(
                    diamondPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = 0.96f),
                            colors.accent.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.85f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                // Top facet highlight
                drawRect(
                    color = Color.White.copy(alpha = 0.34f),
                    topLeft = Offset(0f, 0f),
                    size = androidx.compose.ui.geometry.Size(w, cy * 0.86f)
                )
                // Shimmer sweep beam
                val sweepX = shimmerPhase * w
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                        start = Offset(sweepX - 7f, 0f),
                        end = Offset(sweepX + 7f, h)
                    ),
                    start = Offset(sweepX - 5f, 0f),
                    end = Offset(sweepX + 5f, h),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
            // Facet lines
            drawPath(
                diamondPath,
                color = Color.White.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
                style = Stroke(width = 1.25f, join = StrokeJoin.Round)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(w * 0.14f, cy * 0.86f),
                end = Offset(w * 0.86f, cy * 0.86f),
                strokeWidth = 1.0f
            )
        }

        if (hasUnclaimedReward) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFD859).copy(alpha = pulseAlpha))
                    .border(1.dp, colors.surface, CircleShape)
            )
        }
    }
}

/**
 * Optional compact mini pet on Home (off by default).
 * Renders ONLY the transparent 3D animated pet with tap interaction & free hand-slide drag placement,
 * and no card, border, shadow box, or label.
 */
@Composable
fun HomeMiniPetChip(
    snapshot: PetRewardsSnapshot,
    taskDoneTick: Int,
    allTasksDoneTick: Int,
    onOpenRewards: () -> Unit,
    onDragStart: () -> Unit = {},
    onDragDelta: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val hour = remember { LocalTime.now().hour }
    val isNight = hour >= 22 || hour < 6

    val controller = rememberPetAnimationController(
        isVisibleOnScreen = true,
        reducedMotion = reducedMotion,
        isNight = isNight,
        isBrokenStreak = snapshot.isStreakBrokenSleep
    )

    var isDragging by remember { mutableStateOf(false) }
    val liftScale by animateFloatAsState(
        targetValue = if (isDragging && !reducedMotion) 1.09f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "miniPetLiftScale"
    )
    val currentOnOpenRewards by rememberUpdatedState(onOpenRewards)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    LaunchedEffect(taskDoneTick) {
        if (taskDoneTick > 0) controller.triggerTaskDone()
    }
    LaunchedEffect(allTasksDoneTick) {
        if (allTasksDoneTick > 0) controller.triggerAllTasksDone()
    }

    Box(
        modifier = modifier
            .size(78.dp)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
            }
            .pointerInput(controller) {
                detectTapGestures(
                    onTap = {
                        haptics.buttonPress()
                        controller.triggerTap()
                        currentOnOpenRewards()
                    }
                )
            }
            .pointerInput(controller) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        haptics.buttonPress()
                        currentOnDragStart()
                        controller.beginOrUpdateDrag(Offset.Zero)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentOnDragDelta(dragAmount)
                        val dirX = (dragAmount.x / 18f).coerceIn(-1f, 1f)
                        val dirY = (dragAmount.y / 18f).coerceIn(-1f, 1f)
                        controller.beginOrUpdateDrag(Offset(dirX, dirY))
                    },
                    onDragEnd = {
                        isDragging = false
                        controller.endPointerInteraction()
                        haptics.buttonPress()
                        currentOnDragEnd()
                    },
                    onDragCancel = {
                        isDragging = false
                        controller.endPointerInteraction()
                        currentOnDragEnd()
                    }
                )
            }
            .semantics {
                contentDescription = "Open Companion"
            },
        contentAlignment = Alignment.Center
    ) {
        PetCompanionCanvas(
            species = snapshot.effectiveSpecies,
            stage = snapshot.stage,
            colors = colors,
            auraLevel = snapshot.auraLevel,
            activeAccessories = snapshot.activeAccessories,
            premiumActive = snapshot.premiumEntitlement.isActive,
            premiumUnlocks = snapshot.premiumEntitlement.activeUnlockIds,
            controller = controller,
            showPlatform = false,
            showScenicBackdrop = false,
            modifier = Modifier.fillMaxSize()
        )
    }
}

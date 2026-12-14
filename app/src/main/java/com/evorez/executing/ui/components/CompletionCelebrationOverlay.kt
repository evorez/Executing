package com.evorez.executing.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val originXFrac: Float,
    val originYFrac: Float,
    val vx: Float,
    val vy: Float,
    val gravity: Float,
    val sizeDp: Float,
    val aspect: Float,
    val initialRotation: Float,
    val rotationSpeed: Float,
    val shapeKind: Int, // 0 = rect, 1 = circle, 2 = diamond
    val color: Color
)

object CompletionCelebrationPolicy {
    fun shouldTrigger(
        onboardingCompleted: Boolean,
        previous: Pair<Int, Int>?,
        current: Pair<Int, Int>
    ): Boolean {
        if (!onboardingCompleted || previous == null) return false
        val (prevDone, prevTotal) = previous
        val (done, total) = current
        return prevTotal > 0 &&
            prevDone < prevTotal &&
            total > 0 &&
            done == total &&
            done >= prevDone
    }
}

/**
 * Full-screen non-blocking celebration overlay triggered when the user completes 100% of
 * today's scheduled tasks/habits.
 */
@Composable
fun CompletionCelebrationOverlay(
    visible: Boolean,
    completedCount: Int,
    burstId: Int,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val progress = remember(burstId) { Animatable(0f) }

    val particles = remember(burstId, colors.accent) {
        val palette = listOf(
            colors.accent,
            Color(0xFFF59E0B), // Gold
            Color(0xFF10B981), // Emerald
            Color(0xFF22D3EE), // Cyan
            Color(0xFF8B5CF6), // Violet
            Color(0xFFF43F5E), // Coral
            Color(0xFFFBBF24)  // Warm Amber
        )
        val rng = Random(burstId.toLong() * 7919L + 17L)
        List(78) { idx ->
            val fromCenterBurst = idx < 42
            val angle = if (fromCenterBurst) {
                rng.nextFloat() * PI.toFloat() * 2f
            } else {
                (PI.toFloat() * 0.25f) + rng.nextFloat() * (PI.toFloat() * 0.5f)
            }
            val speed = if (fromCenterBurst) {
                320f + rng.nextFloat() * 680f
            } else {
                120f + rng.nextFloat() * 340f
            }
            ConfettiParticle(
                originXFrac = if (fromCenterBurst) 0.5f + (rng.nextFloat() - 0.5f) * 0.16f else rng.nextFloat(),
                originYFrac = if (fromCenterBurst) 0.22f + (rng.nextFloat() - 0.5f) * 0.08f else -0.04f - rng.nextFloat() * 0.12f,
                vx = cos(angle) * speed * (if (fromCenterBurst) 1f else 0.45f),
                vy = if (fromCenterBurst) sin(angle) * speed - 240f else 180f + rng.nextFloat() * 240f,
                gravity = 640f + rng.nextFloat() * 360f,
                sizeDp = 5.5f + rng.nextFloat() * 6.5f,
                aspect = 0.55f + rng.nextFloat() * 0.75f,
                initialRotation = rng.nextFloat() * 360f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 520f,
                shapeKind = idx % 3,
                color = palette[idx % palette.size]
            )
        }
    }

    LaunchedEffect(visible, burstId, reducedMotion) {
        if (!visible) return@LaunchedEffect
        if (!reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2600, easing = LinearEasing)
            )
        } else {
            delay(2300L)
        }
        onDismiss()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (visible && !reducedMotion) {
            val t = progress.value
            val seconds = t * 2.6f
            val alpha = when {
                t < 0.08f -> (t / 0.08f).coerceIn(0f, 1f)
                t > 0.72f -> ((1f - t) / 0.28f).coerceIn(0f, 1f)
                else -> 1f
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                particles.forEach { p ->
                    val x = p.originXFrac * w + p.vx * seconds
                    val y = p.originYFrac * h + p.vy * seconds + 0.5f * p.gravity * seconds * seconds
                    if (y < -40f || y > h + 40f || x < -40f || x > w + 40f) return@forEach

                    val sizePx = p.sizeDp.dp.toPx()
                    val rot = p.initialRotation + p.rotationSpeed * seconds
                    val c = p.color.copy(alpha = alpha * 0.92f)
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        when (p.shapeKind) {
                            0 -> drawRect(
                                color = c,
                                topLeft = Offset(x - sizePx / 2f, y - (sizePx * p.aspect) / 2f),
                                size = Size(sizePx, sizePx * p.aspect)
                            )
                            1 -> drawCircle(
                                color = c,
                                radius = sizePx * 0.42f,
                                center = Offset(x, y)
                            )
                            else -> {
                                val r = sizePx * 0.55f
                                val diamond = Path().apply {
                                    moveTo(x, y - r)
                                    lineTo(x + r * 0.7f, y)
                                    lineTo(x, y + r)
                                    lineTo(x - r * 0.7f, y)
                                    close()
                                }
                                drawPath(diamond, color = c)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (reducedMotion) fadeIn() else fadeIn(tween(220)) +
                slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { -it / 2 } +
                scaleIn(initialScale = 0.88f),
            exit = if (reducedMotion) fadeOut() else fadeOut(tween(260)) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .executingTopSafePadding()
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.pill),
                color = colors.surfaceElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.55f)),
                shadowElevation = 10.dp,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "100% Daily Execution!",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "All $completedCount scheduled task${if (completedCount == 1) "" else "s"} completed today",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

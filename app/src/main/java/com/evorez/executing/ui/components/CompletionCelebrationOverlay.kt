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
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.WbSunny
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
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
    val shapeKind: Int, // 0 = rect, 1 = circle, 2 = diamond, 3 = streak/bolt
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
 * Full-screen non-blocking celebration overlay with distinct, energetic theme-specific visuals
 * and sound/haptic feedback when 100% of today's scheduled tasks are completed.
 */
@Composable
fun CompletionCelebrationOverlay(
    visible: Boolean,
    completedCount: Int,
    burstId: Int,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    edition: AppEdition = ExecutingTheme.resolved.edition,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val progress = remember(burstId) { Animatable(0f) }

    val themePalette = remember(edition, colors.accent) {
        when (edition) {
            AppEdition.CLASSIC -> listOf(
                colors.accent,
                Color(0xFFEF232C),
                Color(0xFFF59E0B),
                Color(0xFF10B981),
                Color(0xFFFBBF24),
                Color(0xFFFFFFFF)
            )
            AppEdition.VERTEX -> listOf(
                Color(0xFF7CFF1B),
                Color(0xFF22C55E),
                Color(0xFFA3E635),
                Color(0xFF00F5A0),
                Color(0xFFEFFFE3)
            )
            AppEdition.OBSIDIAN -> listOf(
                Color(0xFFA855F7),
                Color(0xFFD946EF),
                Color(0xFF8B5CF6),
                Color(0xFF38BDF8),
                Color(0xFFF3E8FF)
            )
            AppEdition.NEON -> listOf(
                Color(0xFF00F0FF),
                Color(0xFF8B5CF6),
                Color(0xFFFF2CF7),
                Color(0xFF38BDF8),
                Color(0xFF2EE59D)
            )
            AppEdition.LUMINA -> listOf(
                Color(0xFF7B61FF),
                Color(0xFFFF7A59),
                Color(0xFFFBBF24),
                Color(0xFF34D399),
                Color(0xFFF472B6)
            )
        }
    }

    val particles = remember(burstId, edition, themePalette) {
        val rng = Random(burstId.toLong() * 7919L + edition.ordinal * 131L + 17L)
        val count = when (edition) {
            AppEdition.NEON, AppEdition.VERTEX -> 96
            AppEdition.OBSIDIAN -> 88
            else -> 84
        }
        List(count) { idx ->
            val fromCenterBurst = idx < (count * 0.62f).toInt()
            val angle = if (fromCenterBurst) {
                rng.nextFloat() * PI.toFloat() * 2f
            } else {
                (PI.toFloat() * 0.20f) + rng.nextFloat() * (PI.toFloat() * 0.60f)
            }
            val speed = when (edition) {
                AppEdition.VERTEX, AppEdition.NEON -> if (fromCenterBurst) 460f + rng.nextFloat() * 860f else 180f + rng.nextFloat() * 420f
                AppEdition.OBSIDIAN -> if (fromCenterBurst) 360f + rng.nextFloat() * 720f else 140f + rng.nextFloat() * 340f
                AppEdition.LUMINA -> if (fromCenterBurst) 300f + rng.nextFloat() * 620f else 130f + rng.nextFloat() * 300f
                AppEdition.CLASSIC -> if (fromCenterBurst) 380f + rng.nextFloat() * 760f else 160f + rng.nextFloat() * 360f
            }
            val shapeKind = when (edition) {
                AppEdition.VERTEX -> if (idx % 3 == 0) 3 else 2 // sharp laser streaks & geometric shards
                AppEdition.NEON -> if (idx % 2 == 0) 3 else 1 // electric bolts & glowing orbs
                AppEdition.OBSIDIAN -> if (idx % 2 == 0) 2 else 1 // royal diamonds & aura sparks
                AppEdition.LUMINA -> if (idx % 3 == 0) 1 else 0 // soft bokeh circles & pastel petals
                AppEdition.CLASSIC -> idx % 3
            }
            ConfettiParticle(
                originXFrac = if (fromCenterBurst) 0.5f + (rng.nextFloat() - 0.5f) * 0.14f else rng.nextFloat(),
                originYFrac = if (fromCenterBurst) 0.24f + (rng.nextFloat() - 0.5f) * 0.08f else -0.04f - rng.nextFloat() * 0.12f,
                vx = cos(angle) * speed * (if (fromCenterBurst) 1f else 0.45f),
                vy = if (fromCenterBurst) sin(angle) * speed - 260f else 180f + rng.nextFloat() * 260f,
                gravity = when (edition) {
                    AppEdition.LUMINA -> 460f + rng.nextFloat() * 240f
                    AppEdition.OBSIDIAN -> 540f + rng.nextFloat() * 300f
                    else -> 680f + rng.nextFloat() * 380f
                },
                sizeDp = if (shapeKind == 3) 9f + rng.nextFloat() * 9f else 6f + rng.nextFloat() * 7f,
                aspect = if (shapeKind == 3) 0.28f else 0.55f + rng.nextFloat() * 0.75f,
                initialRotation = rng.nextFloat() * 360f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 580f,
                shapeKind = shapeKind,
                color = themePalette[idx % themePalette.size]
            )
        }
    }

    LaunchedEffect(visible, burstId, reducedMotion) {
        if (!visible) return@LaunchedEffect
        haptics.celebration()
        if (!reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2700, easing = LinearEasing)
            )
        } else {
            delay(2300L)
        }
        onDismiss()
    }

    val bannerMeta = when (edition) {
        AppEdition.CLASSIC -> Triple(Icons.Outlined.EmojiEvents, "100% Daily Execution!", colors.accent)
        AppEdition.VERTEX -> Triple(Icons.Outlined.Bolt, "TARGET LOCKED · 100%", Color(0xFF7CFF1B))
        AppEdition.OBSIDIAN -> Triple(Icons.Outlined.AutoAwesome, "PEAK EXECUTION · 100%", Color(0xFFA855F7))
        AppEdition.NEON -> Triple(Icons.Outlined.Bolt, "OVERDRIVE · 100%", Color(0xFF00F0FF))
        AppEdition.LUMINA -> Triple(Icons.Outlined.WbSunny, "Day Complete · 100%", Color(0xFF7B61FF))
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (visible && !reducedMotion) {
            val t = progress.value
            val seconds = t * 2.7f
            val alpha = when {
                t < 0.08f -> (t / 0.08f).coerceIn(0f, 1f)
                t > 0.72f -> ((1f - t) / 0.28f).coerceIn(0f, 1f)
                else -> 1f
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val burstCenter = Offset(w * 0.5f, h * 0.24f)

                // Theme-specific energetic radial shockwave / aura pulse
                val waveRadius = (w * 0.85f) * (t * 1.45f).coerceIn(0f, 1f)
                val waveAlpha = (1f - t).coerceIn(0f, 1f) * 0.48f
                if (waveAlpha > 0.01f) {
                    val primaryWave = bannerMeta.third
                    val secondaryWave = themePalette.getOrElse(1) { primaryWave }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryWave.copy(alpha = waveAlpha * 0.45f), Color.Transparent),
                            center = burstCenter,
                            radius = waveRadius.coerceAtLeast(10f)
                        ),
                        radius = waveRadius.coerceAtLeast(10f),
                        center = burstCenter
                    )
                    drawCircle(
                        color = primaryWave.copy(alpha = waveAlpha),
                        radius = waveRadius,
                        center = burstCenter,
                        style = Stroke(width = if (edition == AppEdition.NEON || edition == AppEdition.VERTEX) 4.dp.toPx() else 2.5.dp.toPx())
                    )
                    if (edition == AppEdition.NEON || edition == AppEdition.OBSIDIAN || edition == AppEdition.LUMINA) {
                        drawCircle(
                            color = secondaryWave.copy(alpha = waveAlpha * 0.72f),
                            radius = (waveRadius * 0.68f).coerceAtLeast(4f),
                            center = burstCenter,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                    if (edition == AppEdition.VERTEX || edition == AppEdition.NEON) {
                        // Radiating electric beams
                        for (ray in 0 until 12) {
                            val a = Math.toRadians(ray * 30.0 + t * 45.0)
                            val r0 = waveRadius * 0.28f
                            val r1 = waveRadius * 0.92f
                            drawLine(
                                color = themePalette[ray % themePalette.size].copy(alpha = waveAlpha * 0.65f),
                                start = Offset(burstCenter.x + cos(a).toFloat() * r0, burstCenter.y + sin(a).toFloat() * r0),
                                end = Offset(burstCenter.x + cos(a).toFloat() * r1, burstCenter.y + sin(a).toFloat() * r1),
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                particles.forEach { p ->
                    val x = p.originXFrac * w + p.vx * seconds
                    val y = p.originYFrac * h + p.vy * seconds + 0.5f * p.gravity * seconds * seconds
                    if (y < -48f || y > h + 48f || x < -48f || x > w + 48f) return@forEach

                    val sizePx = p.sizeDp.dp.toPx()
                    val rot = p.initialRotation + p.rotationSpeed * seconds
                    val c = p.color.copy(alpha = alpha * 0.94f)
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        when (p.shapeKind) {
                            0 -> drawRect(
                                color = c,
                                topLeft = Offset(x - sizePx / 2f, y - (sizePx * p.aspect) / 2f),
                                size = Size(sizePx, sizePx * p.aspect)
                            )
                            1 -> {
                                if (edition == AppEdition.LUMINA || edition == AppEdition.NEON || edition == AppEdition.OBSIDIAN) {
                                    drawCircle(
                                        color = c.copy(alpha = alpha * 0.28f),
                                        radius = sizePx * 0.78f,
                                        center = Offset(x, y)
                                    )
                                }
                                drawCircle(
                                    color = c,
                                    radius = sizePx * 0.42f,
                                    center = Offset(x, y)
                                )
                            }
                            3 -> drawLine(
                                color = c,
                                start = Offset(x - sizePx * 0.7f, y),
                                end = Offset(x + sizePx * 0.7f, y),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            else -> {
                                val r = sizePx * 0.58f
                                val diamond = Path().apply {
                                    moveTo(x, y - r)
                                    lineTo(x + r * 0.72f, y)
                                    lineTo(x, y + r)
                                    lineTo(x - r * 0.72f, y)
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
                slideInVertically(spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) { -it / 2 } +
                scaleIn(initialScale = 0.86f),
            exit = if (reducedMotion) fadeOut() else fadeOut(tween(260)) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .executingTopSafePadding()
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            val badgeAccent = bannerMeta.third
            val cardBg = when (edition) {
                AppEdition.VERTEX -> Color(0xFF0A140A).copy(alpha = 0.96f)
                AppEdition.OBSIDIAN -> Color(0xFF120B21).copy(alpha = 0.96f)
                AppEdition.NEON -> Color(0xFF08142E).copy(alpha = 0.96f)
                AppEdition.LUMINA -> Color(0xFFFFFAF7).copy(alpha = 0.97f)
                AppEdition.CLASSIC -> colors.surfaceElevated.copy(alpha = 0.96f)
            }
            val titleInk = if (edition == AppEdition.LUMINA) Color(0xFF1B1630) else if (edition == AppEdition.CLASSIC) colors.textPrimary else Color.White
            val subInk = if (edition == AppEdition.LUMINA) Color(0xFF5F567C) else if (edition == AppEdition.CLASSIC) colors.textSecondary else Color.White.copy(alpha = 0.78f)

            Surface(
                shape = RoundedCornerShape(ExecutingRadii.pill),
                color = cardBg,
                border = BorderStroke(1.3.dp, badgeAccent.copy(alpha = 0.65f)),
                shadowElevation = 12.dp,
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(badgeAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = bannerMeta.first,
                            contentDescription = null,
                            tint = badgeAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = bannerMeta.second,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = titleInk
                        )
                        Text(
                            text = if (completedCount == 1) {
                                "1 scheduled task finished today"
                            } else {
                                "All $completedCount tasks completed today"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = subInk
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = badgeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

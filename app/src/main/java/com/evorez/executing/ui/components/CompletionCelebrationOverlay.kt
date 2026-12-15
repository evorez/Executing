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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.screens.mochi.LocalMochiColors
import com.evorez.executing.ui.screens.mochi.MochiClayButton
import com.evorez.executing.ui.screens.mochi.MochiClayCard
import com.evorez.executing.ui.screens.mochi.MochiClayFlame3D
import com.evorez.executing.ui.screens.mochi.MochiClayTrophy3D
import com.evorez.executing.ui.screens.mochi.buildMochiPalette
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
    val shapeKind: Int, // 0 = rect, 2 = diamond, 3 = streak/bolt, 4 = angular flame shard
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

object StreakMilestonePolicy {
    fun isSeventhDayMilestone(streakDays: Int): Boolean =
        streakDays >= 7 && streakDays % 7 == 0

    fun highestNewlyReachedSeventhDayMilestone(
        onboardingCompleted: Boolean,
        previousStreaks: Map<Long, Int>?,
        currentStreaks: Map<Long, Int>
    ): Int? {
        if (!onboardingCompleted || previousStreaks == null) return null
        var highest: Int? = null
        for ((habitId, current) in currentStreaks) {
            val prev = previousStreaks[habitId] ?: 0
            if (current > prev && isSeventhDayMilestone(current)) {
                if (highest == null || current > highest) {
                    highest = current
                }
            }
        }
        return highest
    }
}

/**
 * Full-screen non-blocking celebration overlay with distinct theme-specific geometric visuals
 * (strictly zero circular shapes) and a dedicated 7th-day Fire-Style streak celebration on every
 * multiple of 7 (7, 14, 21, 28, ...).
 */
@Composable
fun CompletionCelebrationOverlay(
    visible: Boolean,
    completedCount: Int,
    burstId: Int,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    streakCount: Int = 0,
    isFireMilestone: Boolean = StreakMilestonePolicy.isSeventhDayMilestone(streakCount),
    triggeredByAllComplete: Boolean = true,
    edition: AppEdition = ExecutingTheme.resolved.edition,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val progress = remember(burstId) { Animatable(0f) }
    val fireMode = isFireMilestone || StreakMilestonePolicy.isSeventhDayMilestone(streakCount)

    val firePalette = remember {
        listOf(
            Color(0xFFFFF3CD), // white-hot ember core
            Color(0xFFFFD54F), // molten gold
            Color(0xFFFF9E1B), // blazing amber
            Color(0xFFFF5A1F), // vivid flame orange
            Color(0xFFFF2E3B)  // ember crimson
        )
    }

    val themePalette = remember(edition, colors.accent, fireMode) {
        if (fireMode) {
            firePalette
        } else {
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
                    colors.accent,
                    Color(0xFF22C55E),
                    Color(0xFFA3E635),
                    Color(0xFF00F5A0),
                    Color(0xFFEFFFE3)
                )
                AppEdition.OBSIDIAN -> listOf(
                    colors.accent,
                    Color(0xFFD946EF),
                    Color(0xFF8B5CF6),
                    Color(0xFF38BDF8),
                    Color(0xFFF3E8FF)
                )
                AppEdition.NEON -> listOf(
                    colors.accent,
                    Color(0xFF8B5CF6),
                    Color(0xFFFF2CF7),
                    Color(0xFF38BDF8),
                    Color(0xFF2EE59D)
                )
                AppEdition.LUMINA -> listOf(
                    colors.accent,
                    Color(0xFFFF7A59),
                    Color(0xFFFBBF24),
                    Color(0xFF34D399),
                    Color(0xFFF472B6)
                )
                AppEdition.MOCHI -> listOf(
                    Color(0xFF8B5CF6),
                    Color(0xFFB399FF),
                    Color(0xFFFFC13B),
                    Color(0xFF34C77B),
                    Color(0xFFF26B9A)
                )
                AppEdition.AURA -> listOf(
                    Color(0xFF7364F0),
                    Color(0xFF9487F6),
                    Color(0xFF10B981),
                    Color(0xFFF97316),
                    Color(0xFFC4B5FD)
                )
            }
        }
    }

    val particles = remember(burstId, edition, themePalette, fireMode) {
        val rng = Random(burstId.toLong() * 7919L + edition.ordinal * 131L + (if (fireMode) 777L else 17L))
        val count = when {
            fireMode -> 108
            edition == AppEdition.NEON || edition == AppEdition.VERTEX -> 96
            edition == AppEdition.OBSIDIAN -> 88
            edition == AppEdition.MOCHI -> 56
            else -> 84
        }
        List(count) { idx ->
            if (fireMode) {
                // Upward surging fire-tongue embers & diagonal flame sparks
                val fromBottomRise = idx % 3 != 0
                val xOrigin = if (fromBottomRise) rng.nextFloat() else 0.5f + (rng.nextFloat() - 0.5f) * 0.22f
                val yOrigin = if (fromBottomRise) 0.96f + rng.nextFloat() * 0.14f else 0.26f + (rng.nextFloat() - 0.5f) * 0.08f
                val angle = if (fromBottomRise) {
                    (-PI.toFloat() / 2f) + (rng.nextFloat() - 0.5f) * 0.65f
                } else {
                    rng.nextFloat() * PI.toFloat() * 2f
                }
                val speed = if (fromBottomRise) 420f + rng.nextFloat() * 680f else 360f + rng.nextFloat() * 720f
                val shapeKind = when (idx % 4) {
                    0 -> 4 // angular flame tongue
                    1 -> 3 // blazing ember streak
                    2 -> 2 // glowing diamond spark
                    else -> 4
                }
                ConfettiParticle(
                    originXFrac = xOrigin,
                    originYFrac = yOrigin,
                    vx = cos(angle) * speed * (if (fromBottomRise) 0.45f else 0.85f),
                    vy = sin(angle) * speed - (if (fromBottomRise) 180f else 140f),
                    gravity = if (fromBottomRise) -160f - rng.nextFloat() * 140f else 340f + rng.nextFloat() * 220f,
                    sizeDp = 7f + rng.nextFloat() * 9f,
                    aspect = if (shapeKind == 3) 0.26f else 0.72f + rng.nextFloat() * 0.65f,
                    initialRotation = if (fromBottomRise) (rng.nextFloat() - 0.5f) * 32f else rng.nextFloat() * 360f,
                    rotationSpeed = if (fromBottomRise) (rng.nextFloat() - 0.5f) * 90f else (rng.nextFloat() - 0.5f) * 460f,
                    shapeKind = shapeKind,
                    color = themePalette[idx % themePalette.size]
                )
            } else {
                val fromCenterBurst = idx < (count * 0.62f).toInt()
                val angle = if (fromCenterBurst) {
                    rng.nextFloat() * PI.toFloat() * 2f
                } else {
                    (PI.toFloat() * 0.20f) + rng.nextFloat() * (PI.toFloat() * 0.60f)
                }
                val speed = when (edition) {
                    AppEdition.VERTEX, AppEdition.NEON -> if (fromCenterBurst) 460f + rng.nextFloat() * 860f else 180f + rng.nextFloat() * 420f
                    AppEdition.OBSIDIAN -> if (fromCenterBurst) 360f + rng.nextFloat() * 720f else 140f + rng.nextFloat() * 340f
                    AppEdition.LUMINA, AppEdition.MOCHI, AppEdition.AURA -> if (fromCenterBurst) 300f + rng.nextFloat() * 620f else 130f + rng.nextFloat() * 300f
                    AppEdition.CLASSIC -> if (fromCenterBurst) 380f + rng.nextFloat() * 760f else 160f + rng.nextFloat() * 360f
                }
                // Strictly non-circular geometric shapes only (0 = rect, 2 = diamond, 3 = streak/bolt, 4 = angular shard)
                val shapeKind = when (edition) {
                    AppEdition.VERTEX -> if (idx % 3 == 0) 3 else 2
                    AppEdition.NEON -> if (idx % 2 == 0) 3 else 2
                    AppEdition.OBSIDIAN -> if (idx % 2 == 0) 2 else 0
                    AppEdition.LUMINA, AppEdition.MOCHI, AppEdition.AURA -> when (idx % 3) {
                        0 -> 0
                        1 -> 2
                        else -> 4
                    }
                    AppEdition.CLASSIC -> when (idx % 3) {
                        0 -> 0
                        1 -> 2
                        else -> 3
                    }
                }
                ConfettiParticle(
                    originXFrac = if (fromCenterBurst) 0.5f + (rng.nextFloat() - 0.5f) * 0.14f else rng.nextFloat(),
                    originYFrac = if (fromCenterBurst) 0.24f + (rng.nextFloat() - 0.5f) * 0.08f else -0.04f - rng.nextFloat() * 0.12f,
                    vx = cos(angle) * speed * (if (fromCenterBurst) 1f else 0.45f),
                    vy = if (fromCenterBurst) sin(angle) * speed - 260f else 180f + rng.nextFloat() * 260f,
                    gravity = when (edition) {
                        AppEdition.LUMINA, AppEdition.MOCHI, AppEdition.AURA -> 460f + rng.nextFloat() * 240f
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
    }

    LaunchedEffect(visible, burstId, reducedMotion, fireMode) {
        if (!visible) return@LaunchedEffect
        haptics.celebration()
        if (!reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = if (fireMode) 3100 else 2700, easing = LinearEasing)
            )
        } else {
            delay(2300L)
        }
        onDismiss()
    }

    val bannerMeta = if (fireMode) {
        Triple(Icons.Outlined.LocalFireDepartment, "$streakCount-Day Fire Streak!", Color(0xFFFF6B1A))
    } else {
        when (edition) {
            AppEdition.CLASSIC -> Triple(Icons.Outlined.EmojiEvents, "100% Daily Execution!", colors.accent)
            AppEdition.VERTEX -> Triple(Icons.Outlined.Bolt, "TARGET LOCKED · 100%", colors.accent)
            AppEdition.OBSIDIAN -> Triple(Icons.Outlined.AutoAwesome, "PEAK EXECUTION · 100%", colors.accent)
            AppEdition.NEON -> Triple(Icons.Outlined.Bolt, "OVERDRIVE · 100%", colors.accent)
            AppEdition.LUMINA -> Triple(Icons.Outlined.WbSunny, "Day Complete · 100%", colors.accent)
            AppEdition.MOCHI -> Triple(Icons.Outlined.EmojiEvents, "Great Work!", colors.accent)
            AppEdition.AURA -> Triple(Icons.Outlined.AutoAwesome, "100% Execution!", colors.accent)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (visible && !reducedMotion) {
            val t = progress.value
            val durationSec = if (fireMode) 3.1f else 2.7f
            val seconds = t * durationSec
            val alpha = when {
                t < 0.08f -> (t / 0.08f).coerceIn(0f, 1f)
                t > 0.72f -> ((1f - t) / 0.28f).coerceIn(0f, 1f)
                else -> 1f
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val burstCenter = Offset(w * 0.5f, h * 0.24f)

                if (fireMode) {
                    // 7th-Day Fire-Style Streak Plumes: layered angular flame tongues rising from the bottom (zero circles)
                    val flameProgress = (1f - t * 0.45f).coerceIn(0f, 1f)
                    val flameAlpha = alpha * 0.68f * flameProgress
                    if (flameAlpha > 0.01f) {
                        val tongueCount = 9
                        for (i in 0 until tongueCount) {
                            val baseCenterX = w * ((i + 0.5f) / tongueCount)
                            val tongueW = (w / tongueCount) * 1.45f
                            val sway = sin((t * 10f + i * 1.1f).toDouble()).toFloat() * 14.dp.toPx()
                            val heightBoost = (0.16f + (i % 3) * 0.07f + 0.06f * sin((t * 14f + i).toDouble()).toFloat()) * h
                            val tipY = (h - heightBoost).coerceAtLeast(h * 0.52f)
                            val flamePath = Path().apply {
                                moveTo(baseCenterX - tongueW * 0.5f, h)
                                lineTo(baseCenterX - tongueW * 0.22f + sway * 0.4f, h - heightBoost * 0.55f)
                                lineTo(baseCenterX + sway, tipY)
                                lineTo(baseCenterX + tongueW * 0.24f + sway * 0.4f, h - heightBoost * 0.52f)
                                lineTo(baseCenterX + tongueW * 0.5f, h)
                                close()
                            }
                            drawPath(
                                path = flamePath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFFD54F).copy(alpha = flameAlpha * 0.72f),
                                        Color(0xFFFF6B1A).copy(alpha = flameAlpha * 0.52f),
                                        Color(0xFFFF2E3B).copy(alpha = flameAlpha * 0.26f)
                                    ),
                                    startY = tipY,
                                    endY = h
                                )
                            )
                        }
                    }
                }

                // Non-circular geometric burst pulse (sharp octagonal/diamond prism + radiating lines)
                val waveRadius = (w * 0.85f) * (t * 1.45f).coerceIn(0f, 1f)
                val waveAlpha = (1f - t).coerceIn(0f, 1f) * 0.48f
                if (waveAlpha > 0.01f) {
                    val primaryWave = bannerMeta.third
                    val secondaryWave = themePalette.getOrElse(1) { primaryWave }
                    val sides = if (fireMode) 8 else 6
                    val outerPolygon = Path().apply {
                        for (s in 0 until sides) {
                            val a = Math.toRadians(s * (360.0 / sides) + t * 40.0)
                            val px = burstCenter.x + cos(a).toFloat() * waveRadius
                            val py = burstCenter.y + sin(a).toFloat() * waveRadius
                            if (s == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(
                        path = outerPolygon,
                        color = primaryWave.copy(alpha = waveAlpha),
                        style = Stroke(width = if (fireMode || edition == AppEdition.NEON || edition == AppEdition.VERTEX) 3.5.dp.toPx() else 2.2.dp.toPx())
                    )
                    val innerPolygon = Path().apply {
                        val innerR = (waveRadius * 0.62f).coerceAtLeast(4f)
                        for (s in 0 until sides) {
                            val a = Math.toRadians(s * (360.0 / sides) - t * 30.0)
                            val px = burstCenter.x + cos(a).toFloat() * innerR
                            val py = burstCenter.y + sin(a).toFloat() * innerR
                            if (s == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(
                        path = innerPolygon,
                        color = secondaryWave.copy(alpha = waveAlpha * 0.72f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    for (ray in 0 until 14) {
                        val a = Math.toRadians(ray * (360.0 / 14.0) + t * 52.0)
                        val r0 = waveRadius * 0.22f
                        val r1 = waveRadius * (if (ray % 2 == 0) 0.94f else 0.70f)
                        drawLine(
                            color = themePalette[ray % themePalette.size].copy(alpha = waveAlpha * 0.74f),
                            start = Offset(burstCenter.x + cos(a).toFloat() * r0, burstCenter.y + sin(a).toFloat() * r0),
                            end = Offset(burstCenter.x + cos(a).toFloat() * r1, burstCenter.y + sin(a).toFloat() * r1),
                            strokeWidth = if (fireMode || edition == AppEdition.NEON || edition == AppEdition.VERTEX) 2.6.dp.toPx() else 2.dp.toPx(),
                            cap = StrokeCap.Butt
                        )
                    }
                }

                particles.forEach { p ->
                    val x = p.originXFrac * w + p.vx * seconds
                    val y = p.originYFrac * h + p.vy * seconds + 0.5f * p.gravity * seconds * seconds
                    if (y < -64f || y > h + 64f || x < -64f || x > w + 64f) return@forEach

                    val sizePx = p.sizeDp.dp.toPx()
                    val rot = p.initialRotation + p.rotationSpeed * seconds
                    val c = p.color.copy(alpha = alpha * 0.95f)
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        when (p.shapeKind) {
                            0 -> drawRect(
                                color = c,
                                topLeft = Offset(x - sizePx / 2f, y - (sizePx * p.aspect) / 2f),
                                size = Size(sizePx, sizePx * p.aspect)
                            )
                            3 -> drawLine(
                                color = c,
                                start = Offset(x - sizePx * 0.75f, y),
                                end = Offset(x + sizePx * 0.75f, y),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Butt
                            )
                            4 -> {
                                // Angular flame tongue / chevron shard (strictly non-circular)
                                val r = sizePx * 0.72f
                                val flameShard = Path().apply {
                                    moveTo(x, y - r * 1.15f)
                                    lineTo(x + r * 0.55f, y + r * 0.20f)
                                    lineTo(x, y + r * 0.85f)
                                    lineTo(x - r * 0.55f, y + r * 0.20f)
                                    close()
                                }
                                drawPath(flameShard, color = c)
                            }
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
                .align(if (edition == AppEdition.MOCHI) Alignment.Center else Alignment.TopCenter)
                .executingTopSafePadding()
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            if (edition == AppEdition.MOCHI) {
                val mochiPalette = remember(colors.isDark) {
                    buildMochiPalette(colors.isDark)
                }
                CompositionLocalProvider(LocalMochiColors provides mochiPalette) {
                    MochiClayCard(
                        cornerRadius = 30.dp,
                        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 22.dp),
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (fireMode) {
                                MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                            } else {
                                MochiClayTrophy3D(size = 104.dp, animate = !reducedMotion)
                            }
                            Text(
                                text = if (fireMode) "$streakCount-Day Fire Streak!" else "Great Work!",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = mochiPalette.inkPrimary
                            )
                            Text(
                                text = if (fireMode) {
                                    "Week ${streakCount / 7} milestone ignited — keep the flame alive!"
                                } else {
                                    "You've completed all your habits today."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mochiPalette.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (fireMode) Color(0xFFFF6B1A).copy(alpha = 0.14f) else mochiPalette.clayWell,
                                border = BorderStroke(1.dp, if (fireMode) Color(0xFFFF7A18) else mochiPalette.divider),
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MochiClayFlame3D(size = 18.dp, animate = !reducedMotion && streakCount > 0)
                                    Text(
                                        text = if (streakCount > 0) "$streakCount Day Streak" else "$completedCount Habits Done",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = mochiPalette.inkPrimary
                                    )
                                }
                            }
                            MochiClayButton(
                                text = if (fireMode) "Keep Blazing" else "Awesome",
                                onClick = onDismiss,
                                height = 46.dp
                            )
                        }
                    }
                }
            } else {
                val badgeAccent = bannerMeta.third
                val cardBg = when {
                    fireMode && colors.isDark -> Color(0xFF1A0D06).copy(alpha = 0.96f)
                    fireMode -> Color(0xFFFFF8F2).copy(alpha = 0.97f)
                    edition == AppEdition.VERTEX -> Color(0xFF0A140A).copy(alpha = 0.96f)
                    edition == AppEdition.OBSIDIAN -> Color(0xFF120B21).copy(alpha = 0.96f)
                    edition == AppEdition.NEON -> Color(0xFF08142E).copy(alpha = 0.96f)
                    edition == AppEdition.LUMINA -> Color(0xFFFFFAF7).copy(alpha = 0.97f)
                    edition == AppEdition.MOCHI -> Color(0xFFFAF8FF).copy(alpha = 0.97f)
                    edition == AppEdition.AURA -> Color(0xFFF9F8FD).copy(alpha = 0.97f)
                    else -> colors.surfaceElevated.copy(alpha = 0.96f)
                }
                val titleInk = when {
                    fireMode && !colors.isDark -> Color(0xFF2B1204)
                    fireMode -> Color(0xFFFFF3E0)
                    edition == AppEdition.LUMINA || edition == AppEdition.AURA -> Color(0xFF1B1630)
                    edition == AppEdition.CLASSIC -> colors.textPrimary
                    else -> Color.White
                }
                val subInk = when {
                    fireMode && !colors.isDark -> Color(0xFF7C3B14)
                    fireMode -> Color(0xFFFFCC80)
                    edition == AppEdition.LUMINA || edition == AppEdition.AURA -> Color(0xFF5F567C)
                    edition == AppEdition.CLASSIC -> colors.textSecondary
                    else -> Color.White.copy(alpha = 0.78f)
                }
                val subtitleText = when {
                    fireMode && triggeredByAllComplete && completedCount > 0 ->
                        "Week ${streakCount / 7} Blaze · All $completedCount tasks done"
                    fireMode ->
                        "Week ${streakCount / 7} Milestone · +7 Streak Blaze"
                    completedCount == 1 ->
                        "1 scheduled task finished today"
                    else ->
                        "All $completedCount tasks completed today"
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.4.dp, badgeAccent.copy(alpha = if (fireMode) 0.85f else 0.65f)),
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
                                .clip(RoundedCornerShape(11.dp))
                                .background(badgeAccent.copy(alpha = if (fireMode) 0.24f else 0.18f)),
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
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = subInk
                            )
                        }
                        Icon(
                            imageVector = if (fireMode) Icons.Outlined.LocalFireDepartment else Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = badgeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

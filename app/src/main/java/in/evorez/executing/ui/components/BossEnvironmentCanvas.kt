package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.BossEnvironment
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive
import kotlin.math.cos
import kotlin.math.sin

/**
 * 6 Lightweight Procedural Compose Canvas Environments for Weekly Boss Battles.
 * - Zero image/Lottie dependencies.
 * - Pre-allocated paths/particles via remember; zero per-frame Path allocations.
 * - Honors Reduced Motion, Lite Mode, and ExecutingMotionPolicy.
 */
@Composable
fun BossEnvironmentCanvas(
    environment: BossEnvironment,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reducedMotion: Boolean = ExecutingTheme.reduceMotion,
    modifier: Modifier = Modifier
) {
    val policy = ExecutingTheme.motionPolicy
    val animEnabled = !liteMode && !reducedMotion && !policy.isOff && !policy.isTemporarilyThrottled && policy.allowAmbientLoops
    val lifecycleAnim = rememberLifecycleAnimationActive(enabled = animEnabled)
    val transition = rememberInfiniteTransition(label = "bossEnv")
    val drift by if (lifecycleAnim) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Reverse),
            label = "bossEnvDrift"
        )
    } else {
        remember { mutableFloatStateOf(0.45f) }
    }

    val skyTop = Color(environment.skyTopHex)
    val skyBottom = Color(environment.skyBottomHex)
    val accent = Color(environment.accentHex)
    val silhouette = Color(environment.silhouetteHex)

    // Pre-allocate reusable Path objects once per environment composition
    val ridgePath = remember(environment) { Path() }
    val secondaryPath = remember(environment) { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Sky atmospheric gradient
        drawRect(
            brush = Brush.verticalGradient(colors = listOf(skyTop, skyBottom)),
            size = size
        )

        // Subtle horizon ambient glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * (0.28f + 0.44f * drift), h * 0.34f),
                radius = maxOf(w, h) * 0.62f
            ),
            radius = maxOf(w, h) * 0.62f,
            center = Offset(w * (0.28f + 0.44f * drift), h * 0.34f)
        )

        when (environment) {
            BossEnvironment.EMBER_MOUNTAINS -> {
                ridgePath.reset()
                ridgePath.moveTo(0f, h)
                ridgePath.lineTo(0f, h * 0.66f)
                ridgePath.lineTo(w * 0.24f, h * 0.38f)
                ridgePath.lineTo(w * 0.48f, h * 0.60f)
                ridgePath.lineTo(w * 0.74f, h * 0.32f)
                ridgePath.lineTo(w, h * 0.58f)
                ridgePath.lineTo(w, h)
                ridgePath.close()
                drawPath(ridgePath, color = silhouette.copy(alpha = 0.85f))

                // Rising embers
                for (i in 0 until 10) {
                    val fx = ((i * 0.113f + 0.06f) % 1f) * w
                    val fy = (((1f - drift * 0.35f) + i * 0.09f) % 0.78f) * h
                    drawCircle(
                        color = accent.copy(alpha = 0.42f - (i % 3) * 0.1f),
                        radius = (1.6f + (i % 3) * 0.8f).dp.toPx(),
                        center = Offset(fx, fy)
                    )
                }
            }

            BossEnvironment.FROZEN_VALLEY -> {
                // Aurora ribbon
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.34f), Color(0xFFA7F3D0).copy(alpha = 0.26f), Color.Transparent)
                    ),
                    start = Offset(0f, h * (0.24f + 0.06f * drift)),
                    end = Offset(w, h * (0.18f + 0.08f * (1f - drift))),
                    strokeWidth = 18.dp.toPx(),
                    cap = StrokeCap.Round
                )
                ridgePath.reset()
                ridgePath.moveTo(0f, h)
                ridgePath.lineTo(0f, h * 0.72f)
                ridgePath.lineTo(w * 0.18f, h * 0.44f)
                ridgePath.lineTo(w * 0.36f, h * 0.66f)
                ridgePath.lineTo(w * 0.58f, h * 0.40f)
                ridgePath.lineTo(w * 0.80f, h * 0.64f)
                ridgePath.lineTo(w, h * 0.48f)
                ridgePath.lineTo(w, h)
                ridgePath.close()
                drawPath(ridgePath, color = silhouette.copy(alpha = 0.82f))
            }

            BossEnvironment.MIDNIGHT_FOREST -> {
                // Layered pine canopy silhouettes
                ridgePath.reset()
                ridgePath.moveTo(0f, h)
                ridgePath.lineTo(0f, h * 0.72f)
                for (i in 0 until 7) {
                    val baseX = w * (i / 6f)
                    val peakY = h * (if (i % 2 == 0) 0.44f else 0.54f)
                    ridgePath.lineTo(baseX + w * 0.08f, peakY)
                    ridgePath.lineTo(baseX + w * 0.16f, h * 0.74f)
                }
                ridgePath.lineTo(w, h)
                ridgePath.close()
                drawPath(ridgePath, color = silhouette.copy(alpha = 0.88f))

                // Firefly mist motes
                for (i in 0 until 8) {
                    val fx = ((i * 0.137f + drift * 0.08f) % 1f) * w
                    val fy = (0.26f + (i % 4) * 0.13f) * h
                    drawCircle(
                        color = accent.copy(alpha = 0.48f),
                        radius = 2.2.dp.toPx(),
                        center = Offset(fx, fy)
                    )
                }
            }

            BossEnvironment.ANCIENT_RUINS -> {
                // Ruin monolith pillars & broken arch
                val pillarColor = silhouette.copy(alpha = 0.84f)
                drawRect(pillarColor, topLeft = Offset(w * 0.08f, h * 0.42f), size = Size(w * 0.08f, h * 0.58f))
                drawRect(pillarColor, topLeft = Offset(w * 0.22f, h * 0.54f), size = Size(w * 0.07f, h * 0.46f))
                drawRect(pillarColor, topLeft = Offset(w * 0.76f, h * 0.36f), size = Size(w * 0.09f, h * 0.64f))
                drawRect(pillarColor, topLeft = Offset(w * 0.64f, h * 0.58f), size = Size(w * 0.07f, h * 0.42f))
                drawLine(
                    color = accent.copy(alpha = 0.28f),
                    start = Offset(w * 0.08f, h * 0.42f),
                    end = Offset(w * 0.30f, h * 0.42f),
                    strokeWidth = 3.dp.toPx()
                )
            }

            BossEnvironment.COSMIC_ABYSS -> {
                // Starfield & orbital arc
                for (i in 0 until 18) {
                    val sx = ((i * 0.173f + 0.05f) % 1f) * w
                    val sy = ((i * 0.231f + 0.08f) % 0.82f) * h
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f + (i % 3) * 0.16f),
                        radius = (1.1f + (i % 2) * 0.7f).dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
                drawCircle(
                    color = accent.copy(alpha = 0.26f),
                    radius = minOf(w, h) * 0.55f,
                    center = Offset(w * 0.82f, h * 0.25f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            BossEnvironment.GOLDEN_SANCTUARY -> {
                // Temple columns & solar arch halo
                drawCircle(
                    color = accent.copy(alpha = 0.22f),
                    radius = minOf(w, h) * 0.38f,
                    center = Offset(w * 0.5f, h * 0.46f),
                    style = Stroke(width = 2.dp.toPx())
                )
                secondaryPath.reset()
                secondaryPath.moveTo(0f, h)
                secondaryPath.lineTo(0f, h * 0.68f)
                secondaryPath.lineTo(w * 0.30f, h * 0.52f)
                secondaryPath.lineTo(w * 0.50f, h * 0.38f)
                secondaryPath.lineTo(w * 0.70f, h * 0.52f)
                secondaryPath.lineTo(w, h * 0.68f)
                secondaryPath.lineTo(w, h)
                secondaryPath.close()
                drawPath(secondaryPath, color = silhouette.copy(alpha = 0.78f))
            }
        }
    }
}

/**
 * Procedural collectible Trophy vector illustration for Boss Victory Trophies.
 */
@Composable
fun BossTrophyCanvas(
    artVariant: Int,
    unlocked: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val primary = if (unlocked) accentColor else colors.textTertiary.copy(alpha = 0.45f)
    val baseFill = if (unlocked) accentColor.copy(alpha = 0.16f) else colors.surfaceRecessed

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cupTop = h * 0.16f
        val cupBottom = h * 0.62f
        val cupRadius = minOf(w, h) * 0.28f

        // Halo ring behind unlocked trophies
        if (unlocked) {
            drawCircle(
                color = primary.copy(alpha = 0.22f),
                radius = cupRadius * 1.38f,
                center = Offset(cx, h * 0.38f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Trophy chalice cup
        val cupPath = Path().apply {
            moveTo(cx - cupRadius, cupTop)
            lineTo(cx + cupRadius, cupTop)
            lineTo(cx + cupRadius * 0.55f, cupBottom)
            lineTo(cx - cupRadius * 0.55f, cupBottom)
            close()
        }
        drawPath(cupPath, color = baseFill)
        drawPath(cupPath, color = primary, style = Stroke(width = 2.dp.toPx()))

        // Side handles
        drawArc(
            color = primary,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - cupRadius * 1.35f, cupTop + h * 0.05f),
            size = Size(cupRadius * 0.7f, cupRadius * 0.9f),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawArc(
            color = primary,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx + cupRadius * 0.65f, cupTop + h * 0.05f),
            size = Size(cupRadius * 0.7f, cupRadius * 0.9f),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Stem + Plinth
        drawLine(
            color = primary,
            start = Offset(cx, cupBottom),
            end = Offset(cx, h * 0.78f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = primary,
            topLeft = Offset(cx - cupRadius * 0.75f, h * 0.78f),
            size = Size(cupRadius * 1.5f, h * 0.12f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        // Unique variant star/crest emblem inside cup
        val spokes = 3 + (artVariant.mod(4))
        for (i in 0 until spokes) {
            val a = Math.toRadians((i * (360.0 / spokes) - 90.0))
            val r = cupRadius * 0.38f
            drawLine(
                color = primary,
                start = Offset(cx, h * 0.36f),
                end = Offset(cx + (cos(a) * r).toFloat(), h * 0.36f + (sin(a) * r).toFloat()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

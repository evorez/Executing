package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight original geometric vector art for all 12 Weekly Bosses.
 * Zero external assets; respects Reduced Motion and Lite Mode.
 */
@Composable
fun BossArtworkCanvas(
    artVariant: Int,
    isDefeated: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = ExecutingTheme.colors.accent
) {
    val colors = ExecutingTheme.colors
    val animActive = rememberLifecycleAnimationActive(enabled = !isDefeated)
    val pulseTransition = rememberInfiniteTransition(label = "bossPulse")
    val pulse by if (animActive) {
        pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
            label = "bossScale"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    val primary = if (isDefeated) colors.textTertiary else accentColor
    val secondary = if (isDefeated) colors.border else accentColor.copy(alpha = 0.32f)

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = (minOf(size.width, size.height) * 0.42f) * pulse
        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)

        // Outer subtle crest ring
        drawCircle(color = secondary, radius = r * 1.05f, center = Offset(cx, cy), style = Stroke(1.4.dp.toPx()))

        when (artVariant.mod(12)) {
            0 -> {
                // Hourglass monolith
                val p = Path().apply {
                    moveTo(cx - r * 0.65f, cy - r * 0.72f)
                    lineTo(cx + r * 0.65f, cy - r * 0.72f)
                    lineTo(cx - r * 0.65f, cy + r * 0.72f)
                    lineTo(cx + r * 0.65f, cy + r * 0.72f)
                    close()
                }
                drawPath(p, color = primary, style = stroke)
            }
            1 -> {
                // Shattered prism
                for (i in 0 until 3) {
                    val a = Math.toRadians((i * 120 - 90).toDouble())
                    val px = cx + (r * 0.8f * cos(a)).toFloat()
                    val py = cy + (r * 0.8f * sin(a)).toFloat()
                    drawLine(primary, Offset(cx, cy), Offset(px, py), strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(primary, radius = 4.dp.toPx(), center = Offset(px, py))
                }
            }
            2 -> {
                // Concentric vortex rings
                drawCircle(primary, radius = r * 0.8f, center = Offset(cx, cy), style = stroke)
                drawCircle(primary.copy(alpha = 0.65f), radius = r * 0.48f, center = Offset(cx, cy), style = stroke)
                drawCircle(primary, radius = r * 0.16f, center = Offset(cx, cy))
            }
            3 -> {
                // Tilted chaos diamond
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.85f)
                    lineTo(cx + r * 0.78f, cy)
                    lineTo(cx, cy + r * 0.85f)
                    lineTo(cx - r * 0.78f, cy)
                    close()
                }
                drawPath(p, color = primary, style = stroke)
                drawLine(primary, Offset(cx - r * 0.35f, cy - r * 0.35f), Offset(cx + r * 0.35f, cy + r * 0.35f), 2.dp.toPx())
            }
            4 -> {
                // Crown crest
                val p = Path().apply {
                    moveTo(cx - r * 0.7f, cy + r * 0.5f)
                    lineTo(cx - r * 0.75f, cy - r * 0.35f)
                    lineTo(cx - r * 0.25f, cy + r * 0.05f)
                    lineTo(cx, cy - r * 0.65f)
                    lineTo(cx + r * 0.25f, cy + r * 0.05f)
                    lineTo(cx + r * 0.75f, cy - r * 0.35f)
                    lineTo(cx + r * 0.7f, cy + r * 0.5f)
                    close()
                }
                drawPath(p, color = primary, style = stroke)
            }
            5 -> {
                // Crescent phantom
                drawArc(
                    color = primary,
                    startAngle = -55f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.75f, cy - r * 0.75f),
                    size = Size(r * 1.5f, r * 1.5f),
                    style = stroke
                )
                drawCircle(primary, radius = 3.5.dp.toPx(), center = Offset(cx + r * 0.2f, cy - r * 0.15f))
            }
            6 -> {
                // Dual shield sentinel
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.85f)
                    lineTo(cx + r * 0.72f, cy - r * 0.35f)
                    lineTo(cx + r * 0.5f, cy + r * 0.55f)
                    lineTo(cx, cy + r * 0.88f)
                    lineTo(cx - r * 0.5f, cy + r * 0.55f)
                    lineTo(cx - r * 0.72f, cy - r * 0.35f)
                    close()
                }
                drawPath(p, color = primary, style = stroke)
                drawLine(primary, Offset(cx, cy - r * 0.5f), Offset(cx, cy + r * 0.55f), 2.dp.toPx())
            }
            7 -> {
                // Broken rhythm wave
                val p = Path().apply {
                    moveTo(cx - r * 0.8f, cy)
                    lineTo(cx - r * 0.35f, cy - r * 0.55f)
                    lineTo(cx, cy + r * 0.55f)
                    lineTo(cx + r * 0.4f, cy - r * 0.35f)
                    lineTo(cx + r * 0.8f, cy)
                }
                drawPath(p, color = primary, style = stroke)
            }
            8 -> {
                // Sundial jaws
                drawArc(
                    color = primary,
                    startAngle = 25f,
                    sweepAngle = 310f,
                    useCenter = true,
                    topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
                    size = Size(r * 1.44f, r * 1.44f),
                    style = stroke
                )
            }
            9 -> {
                // Labyrinth arch
                val box = r * 0.75f
                drawRect(primary, topLeft = Offset(cx - box, cy - box), size = Size(box * 2, box * 2), style = stroke)
                drawRect(primary.copy(alpha = 0.65f), topLeft = Offset(cx - box * 0.48f, cy - box * 0.48f), size = Size(box * 0.96f, box * 0.96f), style = stroke)
            }
            10 -> {
                // Horizon eclipse
                drawCircle(primary, radius = r * 0.55f, center = Offset(cx, cy - r * 0.1f), style = stroke)
                drawLine(primary, Offset(cx - r * 0.85f, cy + r * 0.45f), Offset(cx + r * 0.85f, cy + r * 0.45f), 2.8.dp.toPx(), StrokeCap.Round)
            }
            else -> {
                // Obsidian hex core
                val p = Path()
                for (i in 0 until 6) {
                    val a = Math.toRadians((i * 60 - 30).toDouble())
                    val px = cx + (r * 0.82f * cos(a)).toFloat()
                    val py = cy + (r * 0.82f * sin(a)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                drawPath(p, color = primary, style = stroke)
                drawCircle(primary, radius = r * 0.25f, center = Offset(cx, cy))
            }
        }
    }
}

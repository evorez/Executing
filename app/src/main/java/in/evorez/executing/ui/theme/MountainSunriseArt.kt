package `in`.evorez.executing.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Atmospheric Japanese sumi-ink mountain horizon & rising sun study.
 * Multi-layered vector Canvas art: zero bitmap overhead, 120Hz-safe,
 * adapts seamlessly across dark and paper-light themes.
 */
@Composable
fun MountainSunriseArt(
    modifier: Modifier = Modifier,
    height: Dp = 88.dp
) {
    val colors = ExecutingTheme.colors
    val farRangePath = remember { Path() }
    val midRangePath = remember { Path() }
    val nearRidgeLine = remember { Path() }
    val mistLine = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { }
    ) {
        val w = size.width
        val h = size.height

        // Subtle atmospheric horizon wash
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    colors.accent.copy(alpha = if (colors.isDark) 0.05f else 0.04f),
                    Color.Transparent
                )
            )
        )

        // Technical horizon datum ticks (EVOREZ signature detail)
        val horizonY = h * 0.84f
        drawLine(
            color = colors.borderSubtle.copy(alpha = 0.65f),
            start = Offset(0f, horizonY),
            end = Offset(w, horizonY),
            strokeWidth = 0.75.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f))
        )

        // Quiet rising sun disc + soft glow
        val sunCenter = Offset(w * 0.81f, h * 0.36f)
        val sunRadius = h * 0.16f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                    colors.accent.copy(alpha = if (colors.isDark) 0.05f else 0.04f),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = sunRadius * 3.4f
            ),
            radius = sunRadius * 3.4f,
            center = sunCenter
        )
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(
                    colors.accent.copy(alpha = if (colors.isDark) 0.78f else 0.66f),
                    colors.accent.copy(alpha = if (colors.isDark) 0.28f else 0.22f)
                ),
                startY = sunCenter.y - sunRadius,
                endY = sunCenter.y + sunRadius
            ),
            radius = sunRadius,
            center = sunCenter
        )

        // Far range silhouette
        farRangePath.reset()
        farRangePath.moveTo(0f, h * 0.88f)
        farRangePath.cubicTo(
            w * 0.14f, h * 0.54f,
            w * 0.24f, h * 0.60f,
            w * 0.36f, h * 0.68f
        )
        farRangePath.cubicTo(
            w * 0.48f, h * 0.42f,
            w * 0.58f, h * 0.26f,
            w * 0.69f, h * 0.56f
        )
        farRangePath.cubicTo(
            w * 0.80f, h * 0.44f,
            w * 0.90f, h * 0.52f,
            w, h * 0.64f
        )
        farRangePath.lineTo(w, h)
        farRangePath.lineTo(0f, h)
        farRangePath.close()

        drawPath(
            path = farRangePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.72f else 0.58f),
                    Color.Transparent
                ),
                startY = h * 0.26f,
                endY = h
            )
        )

        // Mid mountain silhouette
        midRangePath.reset()
        midRangePath.moveTo(0f, h * 0.94f)
        midRangePath.cubicTo(
            w * 0.16f, h * 0.72f,
            w * 0.28f, h * 0.66f,
            w * 0.44f, h * 0.79f
        )
        midRangePath.cubicTo(
            w * 0.56f, h * 0.58f,
            w * 0.67f, h * 0.50f,
            w * 0.82f, h * 0.74f
        )
        midRangePath.lineTo(w, h * 0.69f)
        midRangePath.lineTo(w, h)
        midRangePath.lineTo(0f, h)
        midRangePath.close()

        drawPath(
            path = midRangePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    colors.surface.copy(alpha = if (colors.isDark) 0.85f else 0.75f),
                    colors.background
                ),
                startY = h * 0.50f,
                endY = h
            )
        )

        // Crisp sumi-ink foreground ridge contour
        nearRidgeLine.reset()
        nearRidgeLine.moveTo(0f, h * 0.94f)
        nearRidgeLine.cubicTo(
            w * 0.16f, h * 0.72f,
            w * 0.28f, h * 0.66f,
            w * 0.44f, h * 0.79f
        )
        nearRidgeLine.cubicTo(
            w * 0.56f, h * 0.58f,
            w * 0.67f, h * 0.50f,
            w * 0.82f, h * 0.74f
        )
        nearRidgeLine.lineTo(w, h * 0.69f)

        drawPath(
            path = nearRidgeLine,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    colors.border.copy(alpha = 0.25f),
                    colors.border.copy(alpha = 0.85f),
                    colors.accent.copy(alpha = 0.45f),
                    colors.border.copy(alpha = 0.35f)
                )
            ),
            style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
        )

        // Subtle morning mist valley curve
        mistLine.reset()
        mistLine.moveTo(w * 0.22f, h * 0.86f)
        mistLine.cubicTo(
            w * 0.40f, h * 0.81f,
            w * 0.58f, h * 0.90f,
            w * 0.78f, h * 0.83f
        )
        drawPath(
            path = mistLine,
            color = colors.textTertiary.copy(alpha = if (colors.isDark) 0.18f else 0.22f),
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

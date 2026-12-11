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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Minimal Japanese-inspired mountain ridge & sunrise illustration.
 * Pure vector Canvas drawing: zero bitmap allocations, 120Hz-safe, theme-adaptive.
 */
@Composable
fun MountainSunriseArt(
    modifier: Modifier = Modifier,
    height: Dp = 84.dp
) {
    val colors = ExecutingTheme.colors
    val backRidgePath = remember { Path() }
    val frontRidgePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { }
    ) {
        val w = size.width
        val h = size.height

        // Subtle sunrise glow orb
        val sunCenter = Offset(w * 0.78f, h * 0.34f)
        val sunRadius = h * 0.28f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.accent.copy(alpha = if (colors.isDark) 0.24f else 0.18f),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = sunRadius * 2.2f
            ),
            radius = sunRadius * 2.2f,
            center = sunCenter
        )
        drawCircle(
            color = colors.accent.copy(alpha = if (colors.isDark) 0.62f else 0.55f),
            radius = sunRadius * 0.55f,
            center = sunCenter
        )

        // Distant mountain silhouette
        backRidgePath.reset()
        backRidgePath.moveTo(0f, h * 0.86f)
        backRidgePath.lineTo(w * 0.18f, h * 0.56f)
        backRidgePath.lineTo(w * 0.36f, h * 0.70f)
        backRidgePath.lineTo(w * 0.58f, h * 0.38f)
        backRidgePath.lineTo(w * 0.78f, h * 0.62f)
        backRidgePath.lineTo(w * 0.92f, h * 0.50f)
        backRidgePath.lineTo(w, h * 0.64f)
        backRidgePath.lineTo(w, h)
        backRidgePath.lineTo(0f, h)
        backRidgePath.close()

        drawPath(
            path = backRidgePath,
            color = colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.72f else 0.65f)
        )

        // Foreground ridge line (Japanese ink brushstroke feel)
        frontRidgePath.reset()
        frontRidgePath.moveTo(0f, h * 0.92f)
        frontRidgePath.lineTo(w * 0.25f, h * 0.66f)
        frontRidgePath.lineTo(w * 0.44f, h * 0.78f)
        frontRidgePath.lineTo(w * 0.68f, h * 0.52f)
        frontRidgePath.lineTo(w * 0.86f, h * 0.72f)
        frontRidgePath.lineTo(w, h * 0.68f)

        drawPath(
            path = frontRidgePath,
            color = colors.border,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

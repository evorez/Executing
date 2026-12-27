package `in`.evorez.executing.ui.screens.journal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiaryPaperPattern
import `in`.evorez.executing.domain.model.isHexColorDark
import kotlin.math.roundToInt

/**
 * Renders realistic diary stationery paper with line/dot/grid rules aligned to the ACTUAL
 * measured [TextLayoutResult] line baselines (for Hindi/English/emoji/scaled fonts/orientation).
 */
@Composable
fun DiaryPaperSurface(
    appearance: DiaryNotebookAppearance,
    textLayoutResult: TextLayoutResult?,
    textVerticalPaddingPx: Float = 0f,
    liteMode: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val paperColor = Color(appearance.effectivePaperHex())
    val isDark = isHexColorDark(appearance.effectivePaperHex())
    val lineBaseColor = Color(appearance.effectiveLineHex())
    val fallbackStepPx = with(density) {
        (appearance.fontSizeSp * appearance.lineSpacingMultiplier).dp.toPx().coerceAtLeast(24f)
    }
    val lineThicknessPx = with(density) { appearance.lineThicknessDp.coerceIn(0.5f, 3f).dp.toPx() }
    val marginPx = with(density) { appearance.horizontalMarginDp.coerceIn(10f, 48f).dp.toPx() }
    val baselineDropPx = with(density) { 4.dp.toPx() }

    Box(
        modifier = modifier.background(paperColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPaperTexture(
                intensity = if (liteMode) 0f else appearance.paperTextureIntensity,
                isDark = isDark
            )
            drawSpineAndBorder(
                appearance = appearance,
                isDark = isDark,
                lineColor = lineBaseColor
            )
            drawPatternAlignedToTextLayout(
                pattern = appearance.paperPattern,
                lineColor = lineBaseColor.copy(alpha = appearance.lineOpacity.coerceIn(0.12f, 1f)),
                lineThicknessPx = lineThicknessPx,
                marginPx = marginPx,
                showLeftMarginLine = appearance.showLeftMarginLine,
                isDark = isDark,
                textLayoutResult = textLayoutResult,
                textTopOffsetPx = textVerticalPaddingPx,
                fallbackStepPx = fallbackStepPx,
                baselineDropPx = baselineDropPx
            )
        }
        content()
    }
}

private fun DrawScope.drawPaperTexture(intensity: Float, isDark: Boolean) {
    val clamped = intensity.coerceIn(0f, 1f)
    if (clamped <= 0.02f) return
    val tint = if (isDark) Color.White else Color(0xFF4A3B28)
    val alpha = clamped * 0.045f
    val step = 28f
    var y = 10f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 12f else 26f
        while (x < size.width) {
            drawCircle(
                color = tint.copy(alpha = alpha),
                radius = 0.9f,
                center = Offset(x, y)
            )
            x += step
        }
        y += step
        row++
    }
}

private fun DrawScope.drawSpineAndBorder(
    appearance: DiaryNotebookAppearance,
    isDark: Boolean,
    lineColor: Color
) {
    val w = size.width
    val h = size.height
    val shadowAlpha = appearance.spineShadowIntensity.coerceIn(0f, 1f) * if (isDark) 0.42f else 0.14f
    if (shadowAlpha > 0.01f) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Black.copy(alpha = 0f)),
                startX = 0f,
                endX = (w * 0.08f).coerceAtLeast(24f)
            ),
            size = Size((w * 0.08f).coerceAtLeast(24f), h)
        )
    }

    if (appearance.showDecorativeBorder) {
        val inset = 14f
        drawRect(
            color = lineColor.copy(alpha = 0.45f),
            topLeft = Offset(inset, inset),
            size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
            style = Stroke(width = 1.4f)
        )
    }
}

/**
 * Computes rule Y positions directly from [TextLayoutResult.getLineBaseline] for every laid-out
 * line, then extrapolates smoothly at the exact measured step down to [canvasHeight].
 */
internal fun computeAlignedRuleYs(
    textLayoutResult: TextLayoutResult?,
    textTopOffsetPx: Float,
    fallbackStepPx: Float,
    baselineDropPx: Float,
    canvasHeight: Float
): List<Float> {
    val result = mutableListOf<Float>()
    val safeStep = fallbackStepPx.coerceAtLeast(18f)

    if (textLayoutResult != null && textLayoutResult.lineCount > 0) {
        val count = textLayoutResult.lineCount
        for (i in 0 until count) {
            val y = textTopOffsetPx + textLayoutResult.getLineBaseline(i) + baselineDropPx
            if (y in 0f..canvasHeight) {
                result.add(y)
            }
        }
        val measuredStep = if (count >= 2) {
            (textLayoutResult.getLineBaseline(count - 1) - textLayoutResult.getLineBaseline(0)) / (count - 1).toFloat()
        } else {
            (textLayoutResult.getLineBottom(0) - textLayoutResult.getLineTop(0))
        }.coerceAtLeast(safeStep * 0.72f)

        var nextY = (textTopOffsetPx + textLayoutResult.getLineBaseline(count - 1) + baselineDropPx) + measuredStep
        while (nextY <= canvasHeight) {
            if (nextY >= 0f) result.add(nextY)
            nextY += measuredStep
        }
    } else {
        var y = textTopOffsetPx + safeStep
        while (y <= canvasHeight) {
            result.add(y)
            y += safeStep
        }
    }
    return result
}

private fun DrawScope.drawPatternAlignedToTextLayout(
    pattern: DiaryPaperPattern,
    lineColor: Color,
    lineThicknessPx: Float,
    marginPx: Float,
    showLeftMarginLine: Boolean,
    isDark: Boolean,
    textLayoutResult: TextLayoutResult?,
    textTopOffsetPx: Float,
    fallbackStepPx: Float,
    baselineDropPx: Float
) {
    val w = size.width
    val h = size.height

    val patternStepFactor = when (pattern) {
        DiaryPaperPattern.NARROW_RULED -> 0.88f
        DiaryPaperPattern.WIDE_RULED -> 1.18f
        else -> 1.0f
    }

    val ruleYs = computeAlignedRuleYs(
        textLayoutResult = textLayoutResult,
        textTopOffsetPx = textTopOffsetPx,
        fallbackStepPx = fallbackStepPx * patternStepFactor,
        baselineDropPx = baselineDropPx,
        canvasHeight = h
    )

    val marginRuleColor = if (isDark) {
        Color(0xFF8B4C58).copy(alpha = 0.55f)
    } else {
        Color(0xFFD67C8A).copy(alpha = 0.55f)
    }

    when (pattern) {
        DiaryPaperPattern.BLANK -> Unit

        DiaryPaperPattern.CLASSIC_RULED,
        DiaryPaperPattern.NARROW_RULED,
        DiaryPaperPattern.WIDE_RULED,
        DiaryPaperPattern.JOURNAL_MARGIN -> {
            val leftStart = if (pattern == DiaryPaperPattern.JOURNAL_MARGIN) marginPx * 0.6f else 0f
            val rightEnd = if (pattern == DiaryPaperPattern.JOURNAL_MARGIN) w - marginPx * 0.4f else w
            ruleYs.forEach { y ->
                drawLine(lineColor, Offset(leftStart, y), Offset(rightEnd, y), strokeWidth = lineThicknessPx)
            }
            if (showLeftMarginLine || pattern == DiaryPaperPattern.JOURNAL_MARGIN) {
                val mx = (marginPx * 1.45f).coerceAtLeast(36f)
                drawLine(marginRuleColor, Offset(mx, 0f), Offset(mx, h), strokeWidth = lineThicknessPx * 1.25f)
            }
        }

        DiaryPaperPattern.VINTAGE_RULED -> {
            // Double hairline at top & soft aged horizontal rules
            val topRuleY = (ruleYs.firstOrNull() ?: textTopOffsetPx) - fallbackStepPx * 0.9f
            if (topRuleY > 8f) {
                drawLine(lineColor.copy(alpha = (lineColor.alpha * 1.1f).coerceAtMost(1f)), Offset(marginPx * 0.5f, topRuleY), Offset(w - marginPx * 0.5f, topRuleY), strokeWidth = lineThicknessPx * 1.3f)
                drawLine(lineColor, Offset(marginPx * 0.5f, topRuleY + 5f), Offset(w - marginPx * 0.5f, topRuleY + 5f), strokeWidth = lineThicknessPx * 0.8f)
            }
            ruleYs.forEach { y ->
                drawLine(lineColor, Offset(marginPx * 0.5f, y), Offset(w - marginPx * 0.5f, y), strokeWidth = lineThicknessPx)
            }
            if (showLeftMarginLine) {
                val mx = (marginPx * 1.45f).coerceAtLeast(36f)
                drawLine(marginRuleColor, Offset(mx, 0f), Offset(mx, h), strokeWidth = lineThicknessPx)
                drawLine(marginRuleColor.copy(alpha = marginRuleColor.alpha * 0.6f), Offset(mx + 4f, 0f), Offset(mx + 4f, h), strokeWidth = lineThicknessPx * 0.8f)
            }
        }

        DiaryPaperPattern.MINIMAL_DASHED -> {
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
            ruleYs.forEach { y ->
                drawLine(
                    color = lineColor,
                    start = Offset(marginPx * 0.6f, y),
                    end = Offset(w - marginPx * 0.6f, y),
                    strokeWidth = lineThicknessPx,
                    pathEffect = dash
                )
            }
        }

        DiaryPaperPattern.DOTTED -> {
            val colStep = if (ruleYs.size >= 2) (ruleYs[1] - ruleYs[0]).coerceAtLeast(24f) else fallbackStepPx
            val dotRadius = (lineThicknessPx * 1.25f).coerceIn(1.2f, 2.8f)
            ruleYs.forEach { y ->
                var x = marginPx * 0.7f
                while (x <= w - marginPx * 0.5f) {
                    drawCircle(color = lineColor, radius = dotRadius, center = Offset(x, y))
                    x += colStep
                }
            }
        }

        DiaryPaperPattern.SQUARE_GRID, DiaryPaperPattern.GRAPH_PAPER -> {
            val cellStep = if (ruleYs.size >= 2) (ruleYs[1] - ruleYs[0]).coerceAtLeast(24f) else fallbackStepPx
            ruleYs.forEach { y ->
                drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = lineThicknessPx)
            }
            var x = (marginPx % cellStep)
            while (x <= w) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = lineThicknessPx)
                x += cellStep
            }
            if (pattern == DiaryPaperPattern.GRAPH_PAPER) {
                val subStep = (cellStep / 2f).coerceAtLeast(10f)
                val subColor = lineColor.copy(alpha = lineColor.alpha * 0.42f)
                var sx = (marginPx % subStep)
                while (sx <= w) {
                    drawLine(subColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = lineThicknessPx * 0.6f)
                    sx += subStep
                }
                val startY = ruleYs.firstOrNull() ?: subStep
                var sy = startY - subStep
                while (sy <= h) {
                    if (sy >= 0f) {
                        drawLine(subColor, Offset(0f, sy), Offset(w, sy), strokeWidth = lineThicknessPx * 0.6f)
                    }
                    sy += subStep
                }
            }
        }

        DiaryPaperPattern.CORNELL_NOTES -> {
            val cueX = (w * 0.24f).coerceIn(72f, 150f)
            val summaryY = h * 0.80f
            drawLine(marginRuleColor, Offset(cueX, 0f), Offset(cueX, summaryY), strokeWidth = lineThicknessPx * 1.5f)
            drawLine(marginRuleColor, Offset(0f, summaryY), Offset(w, summaryY), strokeWidth = lineThicknessPx * 1.5f)
            ruleYs.forEach { y ->
                drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = lineThicknessPx)
            }
        }

        DiaryPaperPattern.MUSIC_STAFF -> {
            val staffStep = (fallbackStepPx * 0.34f).coerceIn(9f, 16f)
            val groupGap = staffStep * 4.5f
            var y = (textTopOffsetPx + 18f).coerceAtLeast(24f)
            while (y + staffStep * 4f < h) {
                for (i in 0 until 5) {
                    val sy = y + i * staffStep
                    drawLine(lineColor, Offset(marginPx * 0.5f, sy), Offset(w - marginPx * 0.5f, sy), strokeWidth = lineThicknessPx)
                }
                y += staffStep * 4f + groupGap
            }
        }
    }
}

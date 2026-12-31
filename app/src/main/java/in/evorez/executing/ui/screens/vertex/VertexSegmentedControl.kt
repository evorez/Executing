package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * VERTEX — geometric modular segments.
 *
 * The cells are the instrument: equal-width modules in a hairline-bordered frame, one divider
 * between each pair of neighbours, and an active accent rail that slides to sit exactly on the top
 * edge of the selected module. No pill container, no glow. The rail position animates on a spring
 * and is read from the draw phase, so moving it never recomposes a label.
 */
@Composable
fun VertexSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val palette = LocalVertexColors.current
    val reduceMotion = ExecutingTheme.resolved.reducedMotion
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val shape = RoundedCornerShape(3.dp)

    val railPosition by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (reduceMotion) spring(stiffness = 12_000f) else spring(dampingRatio = 0.92f, stiffness = 520f),
        label = "vertexRail"
    )
    val railColor = palette.accent
    val dividerColor = palette.cardBorder
    val activeCellTint = palette.accentSoft.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.cardBg)
            .drawBehind {
                val cellW = size.width / items.size
                val clampedRail = railPosition.coerceIn(0f, (items.size - 1).toFloat())
                val tintLeft = clampedRail * cellW

                // Active module tint — flat fill, the instrument highlight.
                drawRect(
                    color = activeCellTint,
                    topLeft = Offset(tintLeft, 0f),
                    size = Size(cellW, size.height)
                )

                // Hairline dividers between modules.
                val dividerPx = 0.8.dp.toPx()
                for (i in 1 until items.size) {
                    val x = i * cellW
                    drawRect(
                        color = dividerColor,
                        topLeft = Offset(x - dividerPx / 2f, 0f),
                        size = Size(dividerPx, size.height)
                    )
                }

                // Animated active accent rail riding the top edge of the selected module.
                val railH = 2.dp.toPx()
                val railInset = 6.dp.toPx()
                drawRect(
                    color = railColor,
                    topLeft = Offset(tintLeft + railInset, 0f),
                    size = Size((cellW - railInset * 2f).coerceAtLeast(1f), railH)
                )

                // Top and bottom hairlines close the module strip into a framed panel.
                drawRect(
                    color = dividerColor,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, dividerPx)
                )
                drawRect(
                    color = dividerColor,
                    topLeft = Offset(0f, size.height - dividerPx),
                    size = Size(size.width, dividerPx)
                )
            }
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(index) }
                        )
                        .semantics { selected = isSelected }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) palette.accent else palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

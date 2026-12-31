package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * CLASSIC — minimal rounded segmented control.
 *
 * One recessed track, an equal-width segment per label, and a single selection indicator that
 * slides between them. The indicator position is animated with a spring and read only inside the
 * draw/layer phases, so the slide never recomposes a label. A short press squashes the pressed
 * segment for tactile feedback; Reduced Motion turns the slide into an instant state change and
 * drops the press scale.
 */
@Composable
fun ClassicSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.resolved.reducedMotion
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val shape = RoundedCornerShape(12.dp)

    val indicatorPosition by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (reduceMotion) spring(stiffness = 12_000f) else spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "classicSegmentIndicator"
    )
    val indicatorFill = colors.surfaceElevated
    val indicatorSecond = colors.surfaceElevated.copy(alpha = 0.94f)
    val indicatorOutline = colors.borderSubtle
    val hairlinePx = ExecutingBorders.hairline

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceRecessed)
            .border(ExecutingBorders.hairline, colors.borderSubtle, shape)
            .drawBehind {
                val segmentW = size.width / items.size
                val inset = ExecutingSpacing.xxs.toPx() / 2f
                val left = (indicatorPosition * segmentW + inset)
                    .coerceIn(0f, (size.width - segmentW).coerceAtLeast(0f))
                val w = (segmentW - inset * 2f).coerceAtLeast(1f)
                val h = (size.height - inset * 2f).coerceAtLeast(1f)
                val radius = 12.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(indicatorFill, indicatorSecond)),
                    topLeft = Offset(left, inset),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawRoundRect(
                    color = indicatorOutline,
                    topLeft = Offset(left, inset),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = hairlinePx.toPx())
                )
            }
            .padding(ExecutingSpacing.xxs)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressScale(interactionSource, targetScale = 0.96f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(index) }
                        )
                        .semantics { selected = isSelected }
                        .padding(vertical = ExecutingSpacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

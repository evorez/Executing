package `in`.evorez.executing.ui.screens.neon

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * NEON — floating individual capsules.
 *
 * Every segment is its own capsule with a gap between them, so the control reads as separate
 * floating keys rather than one track. The selected capsule grows wider to make room for its
 * label, its cyan→violet fill fades in, and its controlled halo rises behind it. The halo is
 * drawn in `drawBehind` with a bounded alpha — no blur, no stacked glow layers — and turns off in
 * Lite Mode. Reduced Motion snaps both the width and the halo instead of tweening them.
 */
@Composable
fun NeonSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val reduceMotion = resolved.reducedMotion
    val glowAllowed = !resolved.liteMode && resolved.glowEnabled
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val capsuleShape = RoundedCornerShape(999.dp)
    val glowColor = palette.cyan
    val glowSecond = palette.violet

    Row(
        modifier = modifier
            .fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
    ) {
        items.forEachIndexed { index, label ->
            val isSelected = index == safeIndex
            val expansion by animateFloatAsState(
                targetValue = if (isSelected) 1.45f else 1f,
                animationSpec = if (reduceMotion) tween(0) else tween(190, easing = ExecutingTheme.motionTokens.easing),
                label = "neonSegmentWeight"
            )
            val illumination by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = if (reduceMotion) tween(0) else tween(210),
                label = "neonSegmentGlow"
            )
            val fillAlpha = illumination
            val borderAlpha = 0.35f + 0.65f * illumination

            Box(
                modifier = Modifier
                    .weight(expansion)
                    .fillMaxHeight()
                    .clip(capsuleShape)
                    .drawBehind {
                        if (glowAllowed && fillAlpha > 0.02f) {
                            // Controlled illumination: one soft halo ellipse, bounded alpha.
                            val haloPad = 5.dp.toPx()
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        glowColor.copy(alpha = 0.20f * fillAlpha),
                                        glowSecond.copy(alpha = 0.22f * fillAlpha),
                                        glowSecond.copy(alpha = 0f)
                                    )
                                ),
                                topLeft = Offset(-haloPad, -haloPad * 0.5f),
                                size = Size(size.width + haloPad * 2f, size.height + haloPad),
                                cornerRadius = CornerRadius(size.height / 2f + haloPad, size.height / 2f + haloPad)
                            )
                        }
                    }
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(
                                palette.cyan.copy(alpha = 0.26f * fillAlpha),
                                palette.violet.copy(alpha = 0.30f * fillAlpha)
                            )
                        ),
                        shape = capsuleShape
                    )
                    .border(
                        width = 1.dp,
                        color = if (isSelected) palette.cyan.copy(alpha = borderAlpha)
                        else palette.cardBorder.copy(alpha = borderAlpha),
                        shape = capsuleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .semantics { selected = isSelected }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) palette.cyan else palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

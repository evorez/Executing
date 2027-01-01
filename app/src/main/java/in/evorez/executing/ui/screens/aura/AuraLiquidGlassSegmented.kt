package `in`.evorez.executing.ui.screens.aura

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.components.rememberSegmentedLens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged

/**
 * AURA — iOS-inspired Liquid Glass segmented control.
 *
 * A translucent capsule track with a selection bubble that behaves like Aura's navigation lens:
 * it tracks the finger 1:1 across segments, squashes and stretches while dragged, bends with
 * velocity, settles on a spring, and carries a delicate inner highlight and a soft shadow. The
 * bubble is drawn in the draw phase from read-only lens values, so a drag frame never recomposes
 * a label.
 *
 * Lite Mode (or glass off): the bubble becomes a flat accent-tinted outline with no shadow, no
 * refraction rim and no deformation. Reduced Motion: the bubble snaps between segments and the
 * elastic terms stay at zero.
 */
@Composable
fun AuraLiquidGlassSegmented(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    if (items.isEmpty()) return
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    val reduceMotion = resolved.reducedMotion
    val flatLens = resolved.liteMode || !resolved.glassEnabled
    val isDark = palette.isDark
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val motionTokens = ExecutingTheme.motionTokens

    val lens = rememberSegmentedLens(
        count = items.size,
        selectedIndex = safeIndex,
        enabled = enabled,
        reduceMotion = reduceMotion,
        springStiffness = motionTokens.springStiffness,
        springDamping = motionTokens.springDamping,
        onSelect = onSelect
    )

    val bubbleFill = remember(isDark, palette.accent, palette.accentMid, palette.cardBg) {
        if (!isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White,
                    palette.cardBg.copy(alpha = 0.92f),
                    palette.accentMid.copy(alpha = 0.16f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.20f),
                    palette.accent.copy(alpha = 0.34f),
                    palette.accent.copy(alpha = 0.14f)
                )
            )
        }
    }
    val bubbleRim = remember(isDark, palette.accent, palette.accentMid) {
        if (!isDark) {
            Brush.verticalGradient(
                listOf(
                    palette.accentMid.copy(alpha = 0.55f),
                    palette.accent.copy(alpha = 0.30f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    palette.accentMid.copy(alpha = 0.60f),
                    palette.accent.copy(alpha = 0.36f)
                )
            )
        }
    }
    val innerHighlight = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.34f else 0.92f),
                Color.White.copy(alpha = 0f),
                Color.White.copy(alpha = if (isDark) 0.10f else 0.26f)
            )
        )
    }
    val refractionEdge = remember(palette.accent, palette.accentMid, isDark) {
        Brush.horizontalGradient(
            listOf(
                palette.accent.copy(alpha = if (isDark) 0.34f else 0.20f),
                palette.accentMid.copy(alpha = if (isDark) 0.22f else 0.12f)
            )
        )
    }
    val bubbleShadow = remember(isDark) {
        Color.Black.copy(alpha = if (isDark) 0.40f else 0.14f)
    }
    val flatFill = remember(palette.accent, isDark) {
        palette.accent.copy(alpha = if (isDark) 0.16f else 0.10f)
    }
    val flatOutline = remember(palette.accent) { palette.accent.copy(alpha = 0.66f) }

    val shape = RoundedCornerShape(ExecutingRadii.pill)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (flatLens) palette.chipInactiveBg
                else if (isDark) palette.cardBg.copy(alpha = 0.72f)
                else palette.chipInactiveBg.copy(alpha = 0.86f)
            )
            .border(1.dp, palette.cardBorder.copy(alpha = 0.70f), shape)
            .then(lens.modifier)
            .drawBehind {
                val segmentW = size.width / items.size
                val inset = 3.dp.toPx()
                val pos = lens.position
                val expand = lens.expand
                val stretch = lens.stretch
                val bend = lens.bend

                val bubbleW = (segmentW * (1f + 0.02f * expand + stretch * 0.5f))
                    .coerceAtMost(size.width - inset * 2f)
                val bubbleCenter = segmentW * (pos + 0.5f)
                val left = (bubbleCenter - bubbleW / 2f)
                    .coerceIn(inset, (size.width - inset - bubbleW).coerceAtLeast(inset))
                val squash = (1f - stretch * 0.20f).coerceIn(0.86f, 1f)
                val top = inset
                val h = (size.height - inset * 2f) * squash
                val topAdj = top + (size.height - inset * 2f - h) / 2f
                val radius = h / 2f
                val cr = CornerRadius(radius, radius)
                val topLeft = Offset(left, topAdj)
                val rectSize = Size(bubbleW, h)

                if (flatLens) {
                    drawRoundRect(color = flatFill, topLeft = topLeft, size = rectSize, cornerRadius = cr)
                    drawRoundRect(
                        color = flatOutline,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cr,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    return@drawBehind
                }

                // Soft depth under the bubble.
                drawRoundRect(
                    color = bubbleShadow,
                    topLeft = Offset(left, topAdj + 1.8f),
                    size = rectSize,
                    cornerRadius = cr
                )
                // Translucent interior.
                drawRoundRect(brush = bubbleFill, topLeft = topLeft, size = rectSize, cornerRadius = cr)
                // Edge refraction just inside the rim.
                drawRoundRect(
                    brush = refractionEdge,
                    topLeft = Offset(left + 1f, topAdj + 1f),
                    size = Size((bubbleW - 2f).coerceAtLeast(1f), (h - 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius((radius - 1f).coerceAtLeast(0f), (radius - 1f).coerceAtLeast(0f)),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Inner highlight, drifting with drag velocity.
                val sheen = (bend * bubbleW * 0.08f).coerceIn(-bubbleW * 0.06f, bubbleW * 0.06f)
                drawRoundRect(
                    brush = innerHighlight,
                    topLeft = Offset(left + 1f + sheen, topAdj + 1f),
                    size = Size((bubbleW - 2f).coerceAtLeast(1f), (h - 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius((radius - 1f).coerceAtLeast(0f), (radius - 1f).coerceAtLeast(0f)),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                // Crisp accent rim.
                drawRoundRect(
                    brush = bubbleRim,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = cr,
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }
            .padding(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            enabled = enabled,
                            onClick = { onSelect(index) }
                        )
                        .semantics { selected = isSelected }
                        .padding(vertical = 7.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) palette.inkPrimary else palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * AURA — segmented control for ranges that outgrow the width of a phone.
 *
 * Same capsule material and selection treatment as [AuraLiquidGlassSegmented], but a range like
 * 7 days / 14 days / 30 days / 12 weeks / 52 weeks carries translations that do not fit a 360dp
 * row. The strip scrolls horizontally, the selected segment is animated into view whenever the
 * selection, the labels or the available width change, and each chip keeps its label rather than
 * truncating to an ellipsis.
 *
 * Scroll position is remembered by `rememberScrollState`, so leaving the tab and returning keeps
 * the strip where it was left. Scrolling mirrors automatically under RTL because the container
 * follows the layout direction — no manual start/end arithmetic.
 */
@Composable
fun AuraScrollableSegmented(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val palette = LocalAuraColors.current
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val shape = RoundedCornerShape(999.dp)

    val scrollState = rememberScrollState()
    // Width of each chip, recorded in layout, so the strip can centre the selection without a
    // text-measuring pass.
    val chipWidths = remember(items.size) { IntArray(items.size) }
    val stripWidth = remember { mutableIntStateOf(0) }

    LaunchedEffect(safeIndex, items, stripWidth.intValue) {
        val chipW = chipWidths.getOrElse(safeIndex) { 0 }
        if (chipW <= 0 || stripWidth.intValue <= 0) return@LaunchedEffect
        val start = (0 until safeIndex).sumOf { chipWidths.getOrElse(it) { 0 } }
        val target = (start + chipW / 2) - stripWidth.intValue / 2
        scrollState.animateScrollTo(target.coerceIn(0, scrollState.maxValue))
    }

    val activeFill = palette.accent
    val activeText = palette.inkPrimary
    val inactiveText = palette.inkSecondary

    Row(
        modifier = modifier
            .onSizeChanged { stripWidth.intValue = it.width }
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, label ->
            val isActive = index == safeIndex
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .onSizeChanged { chipWidths[index] = it.width }
                    .clip(shape)
                    .background(if (isActive) activeFill else palette.chipInactiveBg)
                    .border(
                        width = 1.dp,
                        color = if (isActive) activeFill else palette.cardBorder.copy(alpha = 0.65f),
                        shape = shape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .semantics { selected = isActive }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isActive) activeText else inactiveText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

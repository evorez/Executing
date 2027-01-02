package `in`.evorez.executing.ui.components.ios

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.theme.Ios18Glass
import `in`.evorez.executing.ui.theme.Ios18Palette
import `in`.evorez.executing.ui.theme.Ios18Radii
import `in`.evorez.executing.ui.theme.Ios18Type

/**
 * iOS 18 primitives for the BASE APPEARANCE (CLASSIC) only.
 *
 * These are the building blocks the four classic screens share: frosted glass surfaces with a 0.5dp
 * inner border, 24–28dp squircle cards with a soft ambient-occlusion shadow, the violet→cyan focus
 * ring, the Execution Score ring widget, pill chips and the segmented Weekly/Monthly control.
 */

/** One frosted panel: heavy blur, translucent fill, 0.5dp inner border and a soft AO shadow. */
@Composable
fun Ios18FrostedCard(
    palette: Ios18Palette,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    dark: Boolean = false,
    shadowElevation: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = if (large) Ios18Glass.largeShape else Ios18Glass.cardShape
    val fill = if (dark) palette.glassFill else palette.card
    val stroke = if (dark) palette.glassStroke else palette.cardStroke
    Column(
        modifier = modifier
            .shadow(elevation = shadowElevation, shape = shape, ambientColor = palette.cardShadow, spotColor = palette.cardShadow)
            .clip(shape)
            .background(fill)
            .border(Ios18Glass.STROKE_DP.dp, stroke, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/** A frosted background-less panel, used for cards that carry their own art (score, timer). */
@Composable
fun Ios18GlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = Ios18Glass.cardShape,
    fill: Color,
    highlight: Color,
    stroke: Color,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(highlight, fill), startY = 0f, endY = 420f))
            .border(Ios18Glass.STROKE_DP.dp, stroke, shape),
        content = content
    )
}

/** Section eyebrow: small, tracked-out uppercase label above grouped content. */
@Composable
fun Ios18Eyebrow(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Ios18Type.eyebrow,
        color = color,
        modifier = modifier
    )
}

/**
 * Soft stat card used by the Insights grid and the Home micro-cards: value, caption and an optional
 * trailing glyph. Squircle 24dp, 0.5dp border, no inner dividers.
 */
@Composable
fun Ios18StatCard(
    palette: Ios18Palette,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
    glyph: ImageVector? = null,
    glyphTint: Color = palette.slate,
    valueStyle: androidx.compose.ui.text.TextStyle = Ios18Type.statValue
) {
    Column(
        modifier = modifier
            .clip(Ios18Glass.cardShape)
            .background(palette.card)
            .border(Ios18Glass.STROKE_DP.dp, palette.cardStroke, Ios18Glass.cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value,
                style = valueStyle,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (glyph != null) {
                Icon(
                    imageVector = glyph,
                    contentDescription = null,
                    tint = glyphTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = caption,
            style = Ios18Type.caption,
            color = palette.slate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * The Execution Score ring — a violet→indigo 78% arc over a soft track, with the score in the centre.
 * `progress` is 0..1. `value` is the numeral shown in the middle; `suffix` is the small caption below
 * (e.g. "/ 100" on Insights).
 */
@Composable
fun Ios18ScoreRing(
    progress: Float,
    value: String,
    suffix: String?,
    palette: Ios18Palette,
    modifier: Modifier = Modifier,
    diameter: Dp = 96.dp,
    stroke: Dp = 10.dp,
    onCanvas: Boolean = false
) {
    val track = if (onCanvas) palette.focusCardStroke else palette.trackFill
    val start = palette.violet
    val end = palette.indigo
    Box(modifier = modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(start, end, start)),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = Ios18Type.score,
                color = if (onCanvas) palette.focusInk else palette.ink,
                maxLines = 1
            )
            if (suffix != null) {
                Text(
                    text = suffix,
                    style = Ios18Type.caption,
                    color = if (onCanvas) palette.focusSlate else palette.slate
                )
            }
        }
    }
}

/**
 * The Focus Studio timer ring: a glowing violet→cyan arc, mono timer in the middle, label and session
 * counter underneath. `progress` is 0..1 (elapsed fraction of the planned session).
 */
@Composable
fun Ios18FocusRing(
    progress: Float,
    palette: Ios18Palette,
    modifier: Modifier = Modifier,
    diameter: Dp = 268.dp,
    stroke: Dp = 14.dp,
    center: @Composable () -> Unit
) {
    val safe = progress.coerceIn(0f, 1f)
    Box(modifier = modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            // Glow pass
            drawArc(
                brush = Brush.sweepGradient(listOf(palette.violet, palette.cyan, palette.violet)),
                startAngle = -90f,
                sweepAngle = 360f * safe,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round),
                alpha = 0.22f
            )
            // Track
            drawArc(
                color = palette.focusCardStroke,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Active arc
            drawArc(
                brush = Brush.sweepGradient(listOf(palette.violet, palette.cyan, palette.violet)),
                startAngle = -90f,
                sweepAngle = 360f * safe,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        center()
    }
}

/**
 * Segmented pill control (Weekly / Monthly, All Tasks / Timeline). The active segment is a filled
 * capsule; the inactive one is quiet slate text. Height 40dp.
 */
@Composable
fun Ios18Segmented(
    options: List<String>,
    selectedIndex: Int,
    palette: Ios18Palette,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    activeFill: Color = palette.indigo
) {
    Row(
        modifier = modifier
            .clip(Ios18Glass.pillShape)
            .background(palette.trackFill)
            .border(Ios18Glass.STROKE_DP.dp, palette.cardStroke, Ios18Glass.pillShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(Ios18Glass.pillShape)
                    .background(if (active) activeFill else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = Ios18Type.pillLabel,
                    color = if (active) Color.White else palette.slate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** A small pill chip (filter / capsule) at 12–16dp radius. */
@Composable
fun Ios18PillChip(
    label: String,
    selected: Boolean,
    palette: Ios18Palette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(Ios18Glass.pillShape)
            .background(if (selected) palette.indigo else palette.card)
            .border(Ios18Glass.STROKE_DP.dp, if (selected) Color.Transparent else palette.cardStroke, Ios18Glass.pillShape)
            .clickable(role = Role.Button) { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leading != null) {
            Icon(
                imageVector = leading,
                contentDescription = null,
                tint = if (selected) Color.White else palette.violet,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = Ios18Type.callout,
            color = if (selected) Color.White else palette.ink,
            maxLines = 1
        )
    }
}

/** An icon action pill (search / settings / plus) — translucent glass circle with an icon. */
@Composable
fun Ios18IconPill(
    icon: ImageVector,
    contentDescriptionText: String,
    palette: Ios18Palette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) palette.indigo else palette.card)
            .border(Ios18Glass.STROKE_DP.dp, if (filled) Color.Transparent else palette.cardStroke, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (filled) Color.White else palette.ink,
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

/** A 0.5dp hairline divider. */
@Composable
fun Ios18Hairline(palette: Ios18Palette, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Ios18Glass.STROKE_DP.dp)
            .background(palette.cardStroke)
    )
}

/** Floating frosted bottom tab bar: 32dp radius, 0.5dp stroke, and an active indigo indicator. */
@Composable
fun Ios18TabBar(
    selectedIndex: Int,
    palette: Ios18Palette,
    tabs: List<Ios18Tab>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = Ios18Glass.tabBarShape
    Row(
        modifier = modifier
            .shadow(elevation = 22.dp, shape = shape, ambientColor = palette.cardShadow, spotColor = palette.cardShadow)
            .clip(shape)
            .background(palette.tabBarFill)
            .border(Ios18Glass.STROKE_DP.dp, palette.glassStroke, shape)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, tab ->
            val active = index == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Ios18Radii.chip))
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Ios18Radii.pill))
                        .background(if (active) palette.lavender else Color.Transparent)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (active) palette.indigo else palette.tabInactive,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = tab.label,
                    style = Ios18Type.caption.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                    color = if (active) palette.indigo else palette.tabInactive,
                    maxLines = 1
                )
            }
        }
    }
}

/** One tab in the floating frosted bar. */
data class Ios18Tab(val label: String, val icon: ImageVector)

/** A round affirmative pill button ("Resume Focus"). */
@Composable
fun Ios18ActionPill(
    label: String,
    palette: Ios18Palette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    filledColor: Color = palette.indigo,
    contentColor: Color = Color.White,
    glow: Boolean = false
) {
    val shape = Ios18Glass.pillShape
    Row(
        modifier = modifier
            .then(
                if (glow) Modifier.shadow(elevation = 14.dp, shape = shape, ambientColor = filledColor, spotColor = filledColor)
                else Modifier
            )
            .clip(shape)
            .background(filledColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (leading != null) {
            Icon(imageVector = leading, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
        }
        Text(text = label, style = Ios18Type.pillLabel, color = contentColor, maxLines = 1)
    }
}

/** Small green delta pill ("+12% vs last week"). */
@Composable
fun Ios18DeltaPill(text: String, palette: Ios18Palette, modifier: Modifier = Modifier) {
    val shape = Ios18Glass.pillShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.positiveSoft.copy(alpha = 0.16f))
            .border(Ios18Glass.STROKE_DP.dp, palette.positive.copy(alpha = 0.28f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = text, style = Ios18Type.caption, color = palette.positive, maxLines = 1)
    }
}

/** An empty spacer at the bottom of a list so floating chrome never hides the last row. */
@Composable
fun Ios18BottomSpacer(height: Dp) {
    Spacer(modifier = Modifier.height(height))
}

/** A simple secondary body line used inside cards. */
@Composable
fun Ios18BodyText(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Ios18Type.body,
        color = color,
        modifier = modifier,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/** A muted caption line. */
@Composable
fun Ios18MetaText(text: String, color: Color, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    Text(
        text = text,
        style = Ios18Type.callout,
        color = color,
        modifier = modifier,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** The top-bar action pill used across the classic screens: circle icon button + title row. */
@Composable
fun Ios18TopBar(
    palette: Ios18Palette,
    modifier: Modifier = Modifier,
    left: @Composable RowScope.() -> Unit,
    right: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = left)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = right)
    }
}

/** A frosted card with a titled header row and arbitrary content. */
@Composable
fun Ios18SectionCard(
    palette: Ios18Palette,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Ios18FrostedCard(palette = palette, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, style = Ios18Type.cardTitle, color = palette.ink)
            if (trailing != null) trailing()
        }
        content()
    }
}

/** A rounded habit card row used by the Tasks screen: hollow check circle + title + meta + actions. */
@Composable
fun Ios18HabitRow(
    name: String,
    meta: String,
    checked: Boolean,
    palette: Ios18Palette,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(Ios18Glass.largeShape)
            .background(palette.card)
            .border(Ios18Glass.STROKE_DP.dp, palette.cardStroke, Ios18Glass.largeShape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (checked) palette.emerald else Color.Transparent)
                .border(1.5.dp, if (checked) palette.emerald else palette.slateSoft, CircleShape)
                .clickable(role = Role.Checkbox) { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = name, style = Ios18Type.body, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = meta, style = Ios18Type.caption, color = palette.slate, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = trailing)
        }
    }
}

/** Vertical 7-bar weekly activity strip; values 0..1, rounded bar caps, violet/indigo fills. */
@Composable
fun Ios18WeeklyBars(
    values: List<Float>,
    palette: Ios18Palette,
    modifier: Modifier = Modifier,
    barCount: Int = 7,
    height: Dp = 66.dp
) {
    val safe = if (values.isEmpty()) List(barCount) { 0f } else values.take(barCount)
    Row(
        modifier = modifier.fillMaxWidth().height(height),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        safe.forEach { value ->
            val fraction = value.coerceIn(0f, 1f)
            val isHigh = fraction >= 0.7f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height * fraction.coerceAtLeast(0.22f))
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(
                        Brush.verticalGradient(
                            if (isHigh) listOf(palette.violet, palette.indigo)
                            else listOf(palette.indigo, palette.violet)
                        )
                    )
            )
        }
    }
}

/** A horizontal progress bar with a gradient fill and soft track. */
@Composable
fun Ios18ProgressBar(
    fraction: Float,
    palette: Ios18Palette,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    start: Color = palette.indigo,
    end: Color = palette.violet
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(Ios18Glass.pillShape)
            .background(palette.trackFill)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                .height(height)
                .clip(Ios18Glass.pillShape)
                .background(Brush.horizontalGradient(listOf(start, end)))
        )
    }
}

/** An inline accessibility label helper for composables that draw their own glyph. */
fun Modifier.ios18A11y(label: String): Modifier = this.semantics { contentDescription = label }

/** Placeholder for a value that isn't ready yet. */
fun ios18Dash(): String = "—"

/** Localised label accessor used by shared primitives. */
@Composable
fun ios18Label(key: Int): String = stringResource(key)

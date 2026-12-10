package com.executing.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.executing.app.ui.glass.rememberReducedMotion
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont

/** Opaque redesign card: 16dp radius, one hairline, no blur or heavy shadow. */
@Composable
fun EvoCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    contentPadding: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(EvoTokens.CardRadius)
    val container = if (elevated) tokens.cardElevated else tokens.card
    Box(
        modifier = modifier
            .background(container, shape)
            .border(1.dp, tokens.hairline, shape)
            .padding(contentPadding),
    ) { content() }
}

/** Ring used by Home/Stats. The 600ms sweep is disabled when system animations are off. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 72.dp,
    strokeWidth: Dp = 7.dp,
    content: @Composable () -> Unit = {},
) {
    val tokens = LocalExecutingTokens.current
    val reduced = rememberReducedMotion()
    val target = progress.coerceIn(0f, 1f)
    val animated = remember { Animatable(0f) }
    LaunchedEffect(target, reduced) {
        if (reduced) animated.snapTo(target)
        else animated.animateTo(target, tween(EvoTokens.RingSweepMillis))
    }
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = tokens.hairline,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = tokens.accent,
                startAngle = -90f,
                sweepAngle = 360f * animated.value,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
fun StatTile(
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = modifier, contentPadding = 12.dp) {
        Column(Modifier.fillMaxWidth()) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = tokens.accentText,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.size(8.dp))
            }
            Text(
                value,
                fontFamily = NumericFont,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.size(3.dp))
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EvoCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) }
            .semantics { if (label != null) contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(if (checked) tokens.accent else Color.Transparent, shape)
                .border(1.5.dp, if (checked) tokens.accent else tokens.hairline, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    LucideIcons.Check,
                    contentDescription = null,
                    tint = tokens.onAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun TimeChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    Box(
        modifier = modifier
            .background(tokens.cardElevated, RoundedCornerShape(999.dp))
            .border(1.dp, tokens.hairline, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text,
            fontFamily = NumericFont,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(if (selected) tokens.accent.copy(alpha = 0.18f) else tokens.card, shape)
            .border(
                1.dp,
                if (selected) tokens.accentText else tokens.hairline,
                shape,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) tokens.accentText else tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Null means there is no comparison period, so no misleading delta is shown. */
@Composable
fun DeltaPill(
    delta: Int?,
    modifier: Modifier = Modifier,
    label: String = "vs. yesterday",
) {
    if (delta == null) return
    val tokens = LocalExecutingTokens.current
    val positive = delta > 0
    val negative = delta < 0
    val color = when {
        positive -> tokens.success
        negative -> tokens.danger
        else -> tokens.textSecondary
    }
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            when {
                positive -> "▲ +$delta"
                negative -> "▼ $delta"
                else -> "— 0"
            },
            fontFamily = NumericFont,
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun EvoSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(EvoTokens.ControlRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(tokens.surface, shape)
            .border(1.dp, tokens.hairline, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .clip(shape)
                    .background(if (selected) tokens.accent else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 6.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) tokens.onAccent else tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

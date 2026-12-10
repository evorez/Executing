package com.executing.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.executing.app.ui.glass.l1Glass
import com.executing.app.ui.glass.l3Glass
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalDisplayFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens

/** Original angular E mark with a forward red slash; shared by brand surfaces. */
private fun evorezMark(body: Color, slash: Color): ImageVector =
    ImageVector.Builder(
        name = "EvorezEMark",
        defaultWidth = 48.dp,
        defaultHeight = 48.dp,
        viewportWidth = 48f,
        viewportHeight = 48f,
    ).apply {
        addPath(
            pathData = PathParser().parsePathString("M8,7 H15 V41 H8 Z M15,7 H36 V13 H15 Z M15,21 H32 V27 H15 Z M15,35 H37 V41 H15 Z").toNodes(),
            fill = SolidColor(body),
        )
        addPath(
            pathData = PathParser().parsePathString("M29,4 H40 L22,44 H11 Z").toNodes(),
            fill = SolidColor(slash),
        )
    }.build()

@Composable
fun EvoLogoMark(modifier: Modifier = Modifier) {
    val tokens = LocalExecutingTokens.current
    val mark = remember(tokens.textPrimary) { evorezMark(tokens.textPrimary, EvoTokens.AccentFill) }
    Image(
        imageVector = mark,
        contentDescription = "EVOREZ mark",
        modifier = modifier.size(34.dp),
    )
}

@Composable
fun ExecutingWordmark(
    modifier: Modifier = Modifier,
    color: Color = LocalExecutingTokens.current.textPrimary,
) {
    val text: AnnotatedString = buildAnnotatedString {
        append("E")
        withStyle(SpanStyle(color = EvoTokens.AccentText)) { append("X") }
        append("ECUTING")
    }
    Text(
        text = text,
        modifier = modifier.semantics { contentDescription = "EXECUTING" },
        color = color,
        fontFamily = LocalDisplayFontFamily.current,
        fontWeight = FontWeight.Bold,
        fontSize = MaterialTheme.typography.titleLarge.fontSize,
        letterSpacing = 2.2.sp,
        maxLines = 1,
    )
}

@Composable
fun EvoBrandTopBar(
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    settingsOpen: Boolean = false,
    scrolled: Boolean = false,
) {
    val tokens = LocalExecutingTokens.current
    EvoFloatingHeader(scrolled = scrolled, modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EvoLogoMark()
                Spacer(Modifier.width(10.dp))
                ExecutingWordmark()
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .l1Glass(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (settingsOpen) LucideIcons.X else LucideIcons.Settings2,
                        contentDescription = if (settingsOpen) "Close Settings" else "Settings",
                        tint = if (settingsOpen) tokens.accentText else tokens.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EvoFloatingHeader(
    scrolled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(180),
        label = "header-glass",
    )
    Box(modifier) {
        if (progress > 0.001f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = progress }
                    .l3Glass(RoundedCornerShape(20.dp), lens = false),
            )
        }
        content()
    }
}

@Composable
fun EvoCalendarTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSettings: () -> Unit = {},
    settingsOpen: Boolean = false,
    scrolled: Boolean = false,
) {
    val tokens = LocalExecutingTokens.current
    EvoFloatingHeader(scrolled = scrolled, modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    LucideIcons.ChevronLeft,
                    contentDescription = "Back from Calendar",
                    tint = tokens.textPrimary,
                )
            }
            Spacer(Modifier.width(4.dp))
            Column {
                Text(
                    "Calendar",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary,
                    maxLines = 1,
                )
                Text(
                    "Jump to a day",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.weight(1f))
            EvoLogoMark()
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .l1Glass(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (settingsOpen) LucideIcons.X else LucideIcons.Settings2,
                        contentDescription = if (settingsOpen) "Close Settings" else "Settings",
                        tint = if (settingsOpen) tokens.accentText else tokens.textSecondary,
                    )
                }
            }
        }
    }
}

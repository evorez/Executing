package com.executing.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        modifier = modifier.size(28.dp).evoGeometry("evo-logo"),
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
        fontSize = EvoTokens.TitleSize.sp,
        lineHeight = EvoTokens.TitleLineHeight.sp,
        letterSpacing = 2.sp,
        maxLines = 1,
    )
}

/** L2: 40dp circular, clipped action with a hairline; outer 48dp touch target. */
@Composable
fun EvoHeaderAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    geometryId: String = "evo-header-action",
) {
    val tokens = LocalExecutingTokens.current
    Box(
        modifier = modifier
            .size(EvoTokens.TouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(EvoTokens.TopBarActionSize)
                .evoGeometry(geometryId)
                .clip(CircleShape)
                .background(tokens.cardElevated, CircleShape)
                .border(1.dp, tokens.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) tokens.accentText else tokens.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Solid reserved top bar. The root Scaffold places this below the status bar. */
@Composable
fun EvoBrandTopBar(
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    settingsOpen: Boolean = false,
    @Suppress("UNUSED_PARAMETER") scrolled: Boolean = false,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (tokens.isDark) EvoTokens.TopBar else tokens.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(EvoTokens.TopBarHeight)
                .background(if (tokens.isDark) EvoTokens.TopBar else tokens.background)
                .evoGeometry("evo-top-bar")
                .semantics { contentDescription = "EXECUTING top bar" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(EvoTokens.ScreenPadding))
                EvoLogoMark()
                Spacer(Modifier.width(10.dp))
                ExecutingWordmark()
            }
            EvoHeaderAction(
                icon = if (settingsOpen) LucideIcons.X else LucideIcons.Settings2,
                description = if (settingsOpen) "Close Settings" else "Settings",
                onClick = onSettings,
                active = settingsOpen,
            )
            Spacer(Modifier.width(EvoTokens.Space8))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(tokens.hairline),
        )
    }
}

@Composable
fun EvoCalendarTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSettings: () -> Unit = {},
    settingsOpen: Boolean = false,
    @Suppress("UNUSED_PARAMETER") scrolled: Boolean = false,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (tokens.isDark) EvoTokens.TopBar else tokens.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(EvoTokens.TopBarHeight)
                .evoGeometry("evo-top-bar")
                .semantics { contentDescription = "Calendar top bar" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(EvoTokens.Space4))
            EvoHeaderAction(
                icon = LucideIcons.ChevronLeft,
                description = "Back from Calendar",
                onClick = onBack,
                geometryId = "evo-calendar-back",
            )
            Spacer(Modifier.width(EvoTokens.Space4))
            Column(Modifier.weight(1f)) {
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
            EvoLogoMark()
            Spacer(Modifier.width(EvoTokens.Space4))
            EvoHeaderAction(
                icon = if (settingsOpen) LucideIcons.X else LucideIcons.Settings2,
                description = if (settingsOpen) "Close Settings" else "Settings",
                onClick = onSettings,
                active = settingsOpen,
                geometryId = "evo-calendar-settings",
            )
            Spacer(Modifier.width(EvoTokens.Space8))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(tokens.hairline),
        )
    }
}
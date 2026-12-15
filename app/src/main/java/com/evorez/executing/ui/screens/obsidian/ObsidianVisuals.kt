package com.evorez.executing.ui.screens.obsidian

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.rewards.TopCenterRewardsDiamondSlot
import com.evorez.executing.ui.theme.ExecutingTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.graphics.SolidColor
import com.evorez.executing.ui.navigation.EditionNavItem
import com.evorez.executing.ui.navigation.EditionSlidingNavBar
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow

@Immutable
data class ObsidianColors(
    val isDark: Boolean,
    val amoledBlack: Boolean,
    val canvasBg: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val flameOrange: Color,
    val navBg: Color
)

fun obsidianColorsFor(
    isDark: Boolean,
    amoledBlack: Boolean = true,
    glassIntensity: Float = 0.85f
): ObsidianColors {
    val rawAccent = if (isDark) Color(0xFF9333EA) else Color(0xFF7E22CE)
    val onAccent = Color.White
    val cardAlpha = (0.72f + glassIntensity.coerceIn(0f, 1f) * 0.24f)

    return if (isDark) {
        val baseCanvas = if (amoledBlack) Color(0xFF000000) else Color(0xFF07050E)
        val borderTint = lerp(Color(0xFF231934), rawAccent, 0.38f)
        ObsidianColors(
            isDark = true,
            amoledBlack = amoledBlack,
            canvasBg = baseCanvas,
            cardBg = Color(0xFF0E0B16).copy(alpha = cardAlpha),
            cardSoft = Color(0xFF161124),
            cardBorder = borderTint,
            accent = rawAccent,
            accentBright = lerp(rawAccent, Color.White, 0.26f),
            accentDeep = lerp(rawAccent, Color(0xFF1D0B38), 0.55f),
            accentSoft = rawAccent.copy(alpha = 0.18f),
            onAccent = onAccent,
            inkPrimary = Color(0xFFF6F4FB),
            inkSecondary = Color(0xFFA99EC2),
            inkMuted = Color(0xFF6F6586),
            flameOrange = Color(0xFFFF8A2A),
            navBg = Color(0xFF0B0812)
        )
    } else {
        val borderTint = lerp(Color(0xFFDCD3EE), rawAccent, 0.28f)
        ObsidianColors(
            isDark = false,
            amoledBlack = false,
            canvasBg = Color(0xFFF6F4FC),
            cardBg = Color.White.copy(alpha = 0.94f),
            cardSoft = Color(0xFFEEEAF8),
            cardBorder = borderTint,
            accent = rawAccent,
            accentBright = lerp(rawAccent, Color.White, 0.18f),
            accentDeep = lerp(rawAccent, Color(0xFF1B1033), 0.40f),
            accentSoft = rawAccent.copy(alpha = 0.12f),
            onAccent = onAccent,
            inkPrimary = Color(0xFF140E24),
            inkSecondary = Color(0xFF554A70),
            inkMuted = Color(0xFF83789E),
            flameOrange = Color(0xFFEA580C),
            navBg = Color.White
        )
    }
}

val LocalObsidianColors = compositionLocalOf { obsidianColorsFor(isDark = true) }

enum class ObsidianTab(val label: String) {
    HOME("Home"),
    HABITS("Tasks"),
    INSIGHTS("Insights"),
    FOCUS("Focus"),
    SETTINGS("Settings")
}

@Composable
fun ObsidianBackdropCanvas(
    backdropStyle: String = "VIOLET_MOUNTAINS",
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val resolved = ExecutingTheme.resolved
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.canvasBg)
        if (resolved.liteMode || !resolved.illustrationsEnabled) return@Canvas

        val glowColor = when (backdropStyle) {
            "DEEP_BLUE" -> Color(0xFF2563EB)
            "VIOLET_NEBULA" -> Color(0xFFC026D3)
            else -> palette.accent
        }

        val mistAlpha = if (palette.isDark) 0.22f else 0.11f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = mistAlpha), Color.Transparent),
                center = Offset(size.width * 0.72f, size.height * 0.18f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.72f, size.height * 0.18f)
        )

        if (backdropStyle == "VIOLET_NEBULA") {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentBright.copy(alpha = mistAlpha * 0.95f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.48f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.22f, size.height * 0.48f)
            )
        } else {
            val baseY = size.height * 0.56f
            val farPeak = Path().apply {
                moveTo(0f, baseY)
                lineTo(size.width * 0.18f, baseY - size.height * 0.08f)
                lineTo(size.width * 0.40f, baseY - size.height * 0.03f)
                lineTo(size.width * 0.68f, baseY - size.height * 0.12f)
                lineTo(size.width * 0.88f, baseY - size.height * 0.05f)
                lineTo(size.width, baseY - size.height * 0.08f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = farPeak,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        glowColor.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                        Color.Transparent
                    ),
                    startY = baseY - size.height * 0.12f,
                    endY = size.height
                )
            )

            val nearPeak = Path().apply {
                moveTo(0f, size.height * 0.65f)
                lineTo(size.width * 0.26f, size.height * 0.56f)
                lineTo(size.width * 0.54f, size.height * 0.63f)
                lineTo(size.width * 0.80f, size.height * 0.54f)
                lineTo(size.width, size.height * 0.61f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = nearPeak,
                color = if (palette.isDark) Color(0xFF07050C).copy(alpha = 0.88f)
                else Color(0xFFEBE5F7).copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
fun ObsidianMountainHeroArt(
    backdropStyle: String = "VIOLET_MOUNTAINS",
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val accent = accentOverride ?: when (backdropStyle) {
        "DEEP_BLUE" -> Color(0xFF38BDF8)
        "VIOLET_NEBULA" -> Color(0xFFE879F9)
        else -> palette.accent
    }
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    lerp(Color(0xFF090512), accent, 0.30f),
                    lerp(Color(0xFF180D2E), accent, 0.22f),
                    Color(0xFF07040C)
                )
            )
        )

        val moonCenter = Offset(size.width * 0.74f, size.height * 0.28f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.88f), accent.copy(alpha = 0.45f), Color.Transparent),
                center = moonCenter,
                radius = size.minDimension * 0.36f
            ),
            radius = size.minDimension * 0.36f,
            center = moonCenter
        )
        if (backdropStyle != "VIOLET_NEBULA") {
            drawCircle(
                color = Color(0xFFF5EEFF),
                radius = size.minDimension * 0.08f,
                center = moonCenter
            )
        }

        val backRidge = Path().apply {
            moveTo(0f, size.height * 0.74f)
            lineTo(size.width * 0.22f, size.height * 0.44f)
            lineTo(size.width * 0.44f, size.height * 0.60f)
            lineTo(size.width * 0.66f, size.height * 0.36f)
            lineTo(size.width * 0.88f, size.height * 0.56f)
            lineTo(size.width, size.height * 0.48f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = backRidge,
            brush = Brush.verticalGradient(
                colors = listOf(lerp(Color(0xFF21133A), accent, 0.32f), Color(0xFF0A0612))
            )
        )

        val frontRidge = Path().apply {
            moveTo(0f, size.height * 0.88f)
            lineTo(size.width * 0.16f, size.height * 0.64f)
            lineTo(size.width * 0.38f, size.height * 0.78f)
            lineTo(size.width * 0.62f, size.height * 0.54f)
            lineTo(size.width * 0.84f, size.height * 0.72f)
            lineTo(size.width, size.height * 0.62f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = frontRidge,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF110A1E), Color(0xFF050308))
            )
        )

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.65f), Color.Transparent)
            ),
            start = Offset(size.width * 0.16f, size.height * 0.64f),
            end = Offset(size.width * 0.62f, size.height * 0.54f),
            strokeWidth = 1.6.dp.toPx()
        )
    }
}

@Composable
fun ObsidianTopBrandBar(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onLongPressThemeToggle: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onQuickAdd: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .executingTopSafePadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.linearGradient(listOf(palette.accent, palette.accentDeep))
                    )
                    .border(1.dp, palette.accentBright.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "Executing",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                ),
                color = palette.inkPrimary
            )
        }

        TopCenterRewardsDiamondSlot(modifier = Modifier.align(Alignment.Center))

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ObsidianCircleIconButton(
                icon = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = "Toggle Dark or Light Mode. Long press to open Appearance Studio",
                onClick = onToggleTheme,
                onLongClick = {
                    haptics.segmentSwitch()
                    onLongPressThemeToggle()
                }
            )
            ObsidianCircleIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                onClick = onOpenNotifications
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(palette.accent, palette.accentDeep)))
                    .clickable(onClick = onQuickAdd),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add Task or Habit",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ObsidianCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    tint: Color? = null,
    size: Dp = 34.dp
) {
    val palette = LocalObsidianColors.current
    val resolved = ExecutingTheme.resolved
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (resolved.liteMode) palette.cardSoft.copy(alpha = 1f) else palette.cardSoft.copy(alpha = 0.86f))
            .border(1.dp, palette.cardBorder, CircleShape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: palette.inkPrimary,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun ObsidianGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalObsidianColors.current
    val resolved = ExecutingTheme.resolved
    val themeColors = ExecutingTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val glassActive = !resolved.liteMode && resolved.glassEnabled
    val alphaScale = if (glassActive) resolved.effectiveTransparency.coerceIn(0.46f, 0.96f) else 1f
    val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
    val sheenStrength = if (glassActive) (0.55f + 0.45f * blurNorm) * resolved.effectiveGlassIntensity else 0f

    val fillBrush = remember(palette.isDark, palette.cardBg, palette.cardSoft, alphaScale, glassActive) {
        if (!glassActive) {
            SolidColor(palette.cardBg.copy(alpha = 1f))
        } else if (palette.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF1C1430).copy(alpha = (0.86f * alphaScale).coerceIn(0.42f, 0.95f)),
                    palette.cardBg.copy(alpha = (0.76f * alphaScale).coerceIn(0.36f, 0.92f)),
                    Color(0xFF0B0814).copy(alpha = (0.84f * alphaScale).coerceIn(0.40f, 0.94f))
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (0.94f * alphaScale).coerceIn(0.55f, 0.98f)),
                    palette.cardBg.copy(alpha = (0.84f * alphaScale).coerceIn(0.48f, 0.94f)),
                    palette.cardSoft.copy(alpha = (0.76f * alphaScale).coerceIn(0.44f, 0.92f))
                )
            )
        }
    }

    val borderStroke = when {
        !glassActive -> BorderStroke(
            width = if (highlighted) 1.4.dp else 1.dp,
            color = if (highlighted) palette.accent else palette.cardBorder
        )
        highlighted -> BorderStroke(
            width = 1.4.dp,
            brush = Brush.verticalGradient(
                listOf(palette.accentBright.copy(alpha = 0.88f), palette.accent.copy(alpha = 0.36f))
            )
        )
        else -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    themeColors.glassHighlight.copy(alpha = if (palette.isDark) 0.34f else 0.88f),
                    palette.cardBorder.copy(alpha = 0.78f),
                    palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.16f)
                )
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 5.dp else 7.dp) else 0.dp,
                shadowColor = if (palette.isDark) palette.accent.copy(alpha = 0.11f) else Color(0xFF140E24).copy(alpha = 0.08f)
            )
            .clip(shape)
            .background(fillBrush)
            .then(
                if (sheenStrength > 0.01f) {
                    Modifier.drawBehind {
                        val rPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (if (palette.isDark) 0.11f else 0.36f) * sheenStrength),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.46f
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                } else Modifier
            )
            .border(borderStroke, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

@Composable
fun ObsidianProgressRing(
    completed: Int,
    total: Int,
    size: Dp = 154.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val targetRatio = if (total > 0) (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val ratio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "obsidian_ring_progress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 11.dp.toPx()
            val pad = strokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val topLeft = Offset(pad, pad)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.22f), Color.Transparent)
                )
            )
            drawArc(
                color = palette.cardSoft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            if (ratio > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(palette.accentDeep, palette.accent, palette.accentBright, palette.accent)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * ratio,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (total == 0) {
                Text(
                    text = "No Data",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (size < 130.dp) 13.sp else 18.sp
                    ),
                    color = palette.inkSecondary,
                    maxLines = 1
                )
                Text(
                    text = "No tasks",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = palette.accentBright,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$completed / $total",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Tasks Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSecondary
                )
            }
        }
    }
}

@Composable
fun ObsidianBottomNavBar(
    selectedTab: ObsidianTab,
    onSelectTab: (ObsidianTab) -> Unit,
    modifier: Modifier = Modifier,
    hostedInExternalPill: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalObsidianColors.current
    val tabs = ObsidianTab.entries
    val items = remember {
        tabs.map { tab ->
            when (tab) {
                ObsidianTab.HOME -> EditionNavItem(tab.label, Icons.Rounded.Home, Icons.Outlined.Home)
                ObsidianTab.HABITS -> EditionNavItem(tab.label, Icons.Rounded.Layers, Icons.Outlined.Layers)
                ObsidianTab.INSIGHTS -> EditionNavItem(tab.label, Icons.Rounded.BarChart, Icons.Outlined.BarChart)
                ObsidianTab.FOCUS -> EditionNavItem(tab.label, Icons.Rounded.Timer, Icons.Outlined.Timer)
                ObsidianTab.SETTINGS -> EditionNavItem(tab.label, Icons.Rounded.Settings, Icons.Outlined.Settings)
            }
        }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
        onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
        containerColor = palette.navBg,
        containerBorderColor = palette.cardBorder,
        lensFillBrush = Brush.verticalGradient(
            listOf(
                palette.accent.copy(alpha = 0.28f),
                palette.accent.copy(alpha = 0.14f)
            )
        ),
        lensBorderBrush = SolidColor(palette.accent.copy(alpha = 0.35f)),
        activeContentColor = palette.accentBright,
        inactiveContentColor = palette.inkMuted,
        containerCornerRadius = 999.dp,
        lensCornerRadius = 999.dp,
        horizontalMargin = 18.dp,
        verticalMargin = 10.dp,
        navHeight = 64.dp,
        shadowElevation = if (palette.isDark) 14.dp else 6.dp,
        iconSize = 20.dp,
        labelFontSize = 10.sp,
        hostedInExternalPill = hostedInExternalPill,
        onInteractionChanged = onInteractionChanged,
        modifier = modifier
    )
}

fun obsidianCategoryIcon(category: String, iconKey: String = "", habitName: String = ""): ImageVector {
    val k = "${iconKey.lowercase()} ${habitName.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "fitness" in k || "workout" in k || "train" in k || "gym" in k -> Icons.Outlined.FitnessCenter
        "learn" in k || "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "cod" in k || "tech" in k || "deep work" in k -> Icons.Outlined.Code
        "mind" in k || "medit" in k || "spirit" in k || "health" in k -> Icons.Outlined.SelfImprovement
        "nutrit" in k || "diet" in k || "food" in k -> Icons.Outlined.Restaurant
        "journal" in k || "reflect" in k || "edit" in k -> Icons.Outlined.EditNote
        "work" in k || "career" in k || "focus" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Bolt
    }
}

fun obsidianGoalTitle(title: String, maxChars: Int = 14): String =
    if (title.length <= maxChars) title else title.take(maxChars - 1) + "…"

package com.evorez.executing.ui.screens.neon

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
import com.evorez.executing.ui.theme.ExecutingTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow
import com.evorez.executing.ui.theme.resolveAccentColorForDarkMode

@Immutable
data class NeonColors(
    val isDark: Boolean,
    val canvasBg: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val cyan: Color,
    val violet: Color,
    val magenta: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val flameOrange: Color,
    val navBg: Color
)

fun neonColorsFor(
    isDark: Boolean,
    accentPalette: AccentPalette = AccentPalette.OCEAN_BLUE,
    accentIntensity: Float = 0.85f
): NeonColors {
    val primaryAccent = resolveAccentColorForDarkMode(isDark, accentPalette, accentIntensity)
    return if (isDark) {
        NeonColors(
            isDark = true,
            canvasBg = Color(0xFF070914),
            cardBg = Color(0xFF0E1326).copy(alpha = 0.88f),
            cardSoft = Color(0xFF151C36),
            cardBorder = Color(0xFF28325C),
            cyan = primaryAccent,
            violet = Color(0xFF8B5CF6),
            magenta = Color(0xFFD946EF),
            inkPrimary = Color(0xFFF6F8FF),
            inkSecondary = Color(0xFFA7B2D6),
            inkMuted = Color(0xFF6B779E),
            flameOrange = Color(0xFFFF8A2A),
            navBg = Color(0xFF0B0E1D).copy(alpha = 0.96f)
        )
    } else {
        NeonColors(
            isDark = false,
            canvasBg = Color(0xFFF3F7FF),
            cardBg = Color.White.copy(alpha = 0.95f),
            cardSoft = Color(0xFFE9EFFC),
            cardBorder = Color(0xFFD0DBF5),
            cyan = primaryAccent,
            violet = Color(0xFF7C3AED),
            magenta = Color(0xFFC026D3),
            inkPrimary = Color(0xFF0D142B),
            inkSecondary = Color(0xFF475579),
            inkMuted = Color(0xFF7986A8),
            flameOrange = Color(0xFFEA580C),
            navBg = Color.White.copy(alpha = 0.96f)
        )
    }
}

val LocalNeonColors = compositionLocalOf { neonColorsFor(isDark = true) }

enum class NeonTab(val label: String) {
    HOME("Home"),
    PROGRESS("Progress"),
    ADD("Add"),
    GOALS("Goals"),
    PROFILE("Profile")
}

@Composable
fun NeonBackdropCanvas(modifier: Modifier = Modifier) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.canvasBg)
        if (resolved.liteMode || !resolved.illustrationsEnabled) return@Canvas
        val beamAlpha = if (palette.isDark) 0.16f else 0.08f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.violet.copy(alpha = beamAlpha), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.12f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.15f, size.height * 0.12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.cyan.copy(alpha = beamAlpha * 0.85f), Color.Transparent),
                center = Offset(size.width * 0.90f, size.height * 0.42f),
                radius = size.width * 0.80f
            ),
            radius = size.width * 0.80f,
            center = Offset(size.width * 0.90f, size.height * 0.42f)
        )
    }
}

@Composable
fun NeonSummitMountainArt(modifier: Modifier = Modifier) {
    val palette = LocalNeonColors.current
    Canvas(modifier = modifier) {
        val peakX = size.width * 0.62f
        val peakY = size.height * 0.24f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.violet.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(peakX, peakY),
                radius = size.minDimension * 0.65f
            ),
            radius = size.minDimension * 0.65f,
            center = Offset(peakX, peakY)
        )

        val mainPeak = Path().apply {
            moveTo(0f, size.height)
            lineTo(size.width * 0.18f, size.height * 0.72f)
            lineTo(size.width * 0.34f, size.height * 0.82f)
            lineTo(peakX, peakY)
            lineTo(size.width * 0.88f, size.height * 0.74f)
            lineTo(size.width, size.height * 0.68f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(
            path = mainPeak,
            brush = Brush.verticalGradient(
                colors = listOf(palette.violet.copy(alpha = 0.85f), Color(0xFF141838).copy(alpha = 0.92f))
            )
        )

        val cyanSlope = Path().apply {
            moveTo(peakX, peakY)
            lineTo(size.width * 0.44f, size.height * 0.95f)
            lineTo(size.width * 0.68f, size.height * 0.95f)
            close()
        }
        drawPath(
            path = cyanSlope,
            brush = Brush.verticalGradient(
                colors = listOf(palette.cyan.copy(alpha = 0.55f), Color.Transparent)
            )
        )

        // Glowing Summit Flagpole + Flag
        val poleTop = Offset(peakX, peakY - size.height * 0.17f)
        drawLine(
            color = Color.White,
            start = Offset(peakX, peakY),
            end = poleTop,
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(poleTop.x, poleTop.y)
            lineTo(poleTop.x + size.width * 0.10f, poleTop.y + size.height * 0.05f)
            lineTo(poleTop.x, poleTop.y + size.height * 0.10f)
            close()
        }
        drawPath(path = flag, color = Color.White)
    }
}

@Composable
fun NeonTopBrandBar(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onLongPressThemeToggle: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .executingTopSafePadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(palette.violet, palette.cyan))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "EXECUTING",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                ),
                color = palette.inkPrimary
            )
            Text(
                text = "Neon",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.cyan
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeonCircleIconButton(
                icon = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = "Toggle Dark or Light Mode. Long press to open Appearance Studio",
                onClick = onToggleTheme,
                onLongClick = {
                    haptics.segmentSwitch()
                    onLongPressThemeToggle()
                }
            )
            Box {
                NeonCircleIconButton(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    onClick = onOpenNotifications
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.cyan)
                        .align(Alignment.TopEnd)
                )
            }
            NeonCircleIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Settings",
                onClick = onOpenSettings
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NeonCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 36.dp
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(if (resolved.liteMode) palette.cardSoft.copy(alpha = 1f) else palette.cardSoft.copy(alpha = 0.85f))
            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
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
            tint = palette.inkPrimary,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderBrush: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val themeColors = ExecutingTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val cardColor = when {
        resolved.liteMode || !resolved.glassEnabled -> palette.cardBg.copy(alpha = 1f)
        else -> palette.cardBg.copy(alpha = resolved.effectiveTransparency.coerceIn(0.45f, 0.99f))
    }
    val effectiveBorder = when {
        resolved.liteMode -> BorderStroke(1.dp, palette.cardBorder)
        borderBrush != null -> BorderStroke(1.2.dp, borderBrush)
        resolved.glassEnabled -> BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    themeColors.glassHighlight.copy(alpha = if (palette.isDark) 0.24f else 0.70f),
                    palette.cardBorder
                )
            )
        )
        else -> BorderStroke(1.dp, palette.cardBorder)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled && !palette.isDark) 3.dp else 0.dp,
                shadowColor = Color(0x14000000)
            )
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = cardColor,
        shadowElevation = 0.dp,
        border = effectiveBorder
    ) {
        content()
    }
}

@Composable
fun NeonProgressRing(
    percent: Int,
    subtitle: String = "Progress",
    size: Dp = 112.dp,
    strokeDp: Dp = 10.dp,
    hasData: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    val targetRatio = if (hasData) (percent.coerceIn(0, 100)) / 100f else 0f
    val ratio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "neon_ring_progress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeDp.toPx()
            val pad = stroke / 2f + 2.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val topLeft = Offset(pad, pad)

            drawArc(
                color = palette.cardSoft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (ratio > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(palette.cyan, palette.violet, palette.magenta, palette.cyan)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * ratio,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hasData) "$percent%" else "No Data",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (hasData) 20.sp else if (size < 80.dp) 10.5.sp else 15.sp
                ),
                color = if (hasData) palette.inkPrimary else palette.inkSecondary,
                maxLines = 1
            )
            if (hasData && subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun NeonBottomNavBar(
    selectedTab: NeonTab,
    onSelectTab: (NeonTab) -> Unit,
    modifier: Modifier = Modifier,
    hostedInExternalPill: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalNeonColors.current
    val tabs = NeonTab.entries
    val items = remember {
        tabs.map { tab ->
            when (tab) {
                NeonTab.HOME -> EditionNavItem(tab.label, Icons.Rounded.Home, Icons.Outlined.Home)
                NeonTab.PROGRESS -> EditionNavItem(tab.label, Icons.Rounded.BarChart, Icons.Outlined.BarChart)
                NeonTab.ADD -> EditionNavItem(tab.label, Icons.Rounded.Add, Icons.Outlined.Add)
                NeonTab.GOALS -> EditionNavItem(tab.label, Icons.Rounded.TrackChanges, Icons.Outlined.TrackChanges)
                NeonTab.PROFILE -> EditionNavItem(tab.label, Icons.Rounded.Person, Icons.Outlined.Person)
            }
        }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
        onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
        containerColor = palette.navBg,
        containerBorderColor = palette.cardBorder,
        lensFillBrush = Brush.linearGradient(
            listOf(
                palette.violet.copy(alpha = 0.42f),
                palette.cyan.copy(alpha = 0.22f)
            )
        ),
        lensBorderBrush = SolidColor(palette.violet.copy(alpha = 0.7f)),
        activeContentColor = if (palette.isDark) Color.White else palette.violet,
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

fun neonIconForKey(key: String, category: String = ""): ImageVector = when {
    key == "water" || category.equals("Hydration", true) -> Icons.Outlined.WaterDrop
    key == "fitness" || category.equals("Fitness", true) -> Icons.Outlined.FitnessCenter
    key == "reading" || category.equals("Learning", true) -> Icons.Outlined.AutoStories
    key == "mindfulness" || category.equals("Mindfulness", true) -> Icons.Outlined.SelfImprovement
    key == "sleep" || category.equals("Sleep", true) -> Icons.Outlined.Bedtime
    key == "laptop" || category.equals("Productivity", true) -> Icons.Outlined.LaptopMac
    key == "coding" -> Icons.Outlined.Code
    key == "journal" -> Icons.Outlined.EditNote
    key == "work" || category.equals("Work", true) -> Icons.Outlined.WorkOutline
    else -> Icons.Outlined.Bolt
}

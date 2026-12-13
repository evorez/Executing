package com.evorez.executing.ui.screens.halo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow
import com.evorez.executing.ui.theme.ExecutingTheme
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.ui.navigation.EditionNavItem
import com.evorez.executing.ui.navigation.EditionSlidingNavBar

data class HaloPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val blue: Color,
    val purple: Color,
    val lavenderSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val coral: Color,
    val gold: Color,
    val sky: Color,
    val divider: Color
)

fun buildHaloPalette(darkMode: Boolean): HaloPalette = if (!darkMode) {
    HaloPalette(
        isDark = false,
        bgTop = Color(0xFFEAE8FF),
        bgMid = Color(0xFFF6F6FD),
        bgBottom = Color(0xFFEEF1FC),
        cardBg = Color(0xEEFFFFFF),
        cardSoft = Color(0xFFF3F1FC),
        cardBorder = Color(0xFFE8E4F8),
        inkPrimary = Color(0xFF141528),
        inkSecondary = Color(0xFF5D617D),
        inkMuted = Color(0xFF9397B3),
        blue = Color(0xFF4C7EFF),
        purple = Color(0xFF6B4EFF),
        lavenderSoft = Color(0xFFEAE5FF),
        emerald = Color(0xFF16A34A),
        emeraldSoft = Color(0xFFE3FAEC),
        coral = Color(0xFFF97316),
        gold = Color(0xFFF59E0B),
        sky = Color(0xFF0EA5E9),
        divider = Color(0xFFE8E6F5)
    )
} else {
    HaloPalette(
        isDark = true,
        bgTop = Color(0xFF121226),
        bgMid = Color(0xFF0D0E1C),
        bgBottom = Color(0xFF14162B),
        cardBg = Color(0xE61B1D36),
        cardSoft = Color(0xFF242746),
        cardBorder = Color(0xFF32365E),
        inkPrimary = Color(0xFFF6F7FF),
        inkSecondary = Color(0xFFBDC1DF),
        inkMuted = Color(0xFF7D82A8),
        blue = Color(0xFF608CFF),
        purple = Color(0xFF8B6EFF),
        lavenderSoft = Color(0xFF2B2856),
        emerald = Color(0xFF22C55E),
        emeraldSoft = Color(0xFF143525),
        coral = Color(0xFFFB923C),
        gold = Color(0xFFFBBF24),
        sky = Color(0xFF38BDF8),
        divider = Color(0xFF2A2E52)
    )
}

val LocalHaloColors = compositionLocalOf { buildHaloPalette(false) }
val LocalHaloBottomClearance = compositionLocalOf { 108.dp }

enum class HaloTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    INSIGHTS("Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    GOALS("Goals", Icons.Rounded.Flag, Icons.Outlined.Flag),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.AccountCircle)
}

@Composable
fun HaloAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalHaloColors.current
    val resolved = ExecutingTheme.resolved
    if (resolved.liteMode || !resolved.illustrationsEnabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bgTop)
        ) {
            content()
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
            )
    ) {
        // Subtle pearl-lavender mountain sunrise art in upper right matching Reference Image 1
        Canvas(modifier = Modifier.fillMaxWidth().height(290.dp)) {
            val w = size.width
            val h = size.height

            // Soft pale sun orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (!palette.isDark) {
                        listOf(Color(0xE6FFF7E0), Color(0x66FFE8C2), Color.Transparent)
                    } else {
                        listOf(Color(0x558B6EFF), Color(0x22608CFF), Color.Transparent)
                    },
                    center = Offset(w * 0.72f, h * 0.56f),
                    radius = w * 0.24f
                ),
                center = Offset(w * 0.72f, h * 0.56f),
                radius = w * 0.24f
            )
            drawCircle(
                color = if (!palette.isDark) Color(0xFFFDF7E7) else Color(0x44A78BFA),
                radius = w * 0.048f,
                center = Offset(w * 0.72f, h * 0.56f)
            )

            // Back mountain ridge
            val back = Path().apply {
                moveTo(w * 0.20f, h * 0.92f)
                lineTo(w * 0.56f, h * 0.65f)
                lineTo(w * 0.74f, h * 0.73f)
                lineTo(w * 0.90f, h * 0.48f)
                lineTo(w, h * 0.58f)
                lineTo(w, h)
                lineTo(w * 0.20f, h)
                close()
            }
            drawPath(
                path = back,
                brush = Brush.verticalGradient(
                    if (!palette.isDark) {
                        listOf(Color(0x88A5AEFA), Color(0x00EEF1FC))
                    } else {
                        listOf(Color(0x554A4F9E), Color(0x000D0E1C))
                    }
                )
            )

            // Front lavender mountain ridge
            val front = Path().apply {
                moveTo(w * 0.34f, h * 0.96f)
                lineTo(w * 0.62f, h * 0.74f)
                lineTo(w * 0.80f, h * 0.82f)
                lineTo(w * 0.94f, h * 0.64f)
                lineTo(w, h * 0.70f)
                lineTo(w, h)
                lineTo(w * 0.34f, h)
                close()
            }
            drawPath(
                path = front,
                brush = Brush.verticalGradient(
                    if (!palette.isDark) {
                        listOf(Color(0x70C4B5FD), Color(0x00F6F6FD))
                    } else {
                        listOf(Color(0x443B3475), Color(0x000D0E1C))
                    }
                )
            )
        }
        content()
    }
}

@Composable
fun HaloCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tint: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalHaloColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)

    if (resolved.liteMode || !resolved.glassEnabled) {
        val solidColor = tint ?: if (!palette.isDark) Color.White else Color(0xFF171930)
        Surface(
            modifier = modifier
                .clip(shape)
                .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
            shape = shape,
            color = solidColor,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, borderColor ?: palette.cardBorder)
        ) {
            Box(content = content)
        }
        return
    }

    val glassAlpha = resolved.effectiveTransparency.coerceIn(0.42f, 0.99f)
    val fillBrush = remember(palette.isDark, tint, glassAlpha) {
        if (tint != null) {
            Brush.linearGradient(
                listOf(
                    tint.copy(alpha = (tint.alpha * glassAlpha).coerceIn(0.32f, 0.98f)),
                    tint.copy(alpha = (tint.alpha * glassAlpha * 0.88f).coerceIn(0.28f, 0.94f))
                )
            )
        } else if (!palette.isDark) {
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = glassAlpha), Color(0xFFFBFBFF).copy(alpha = (glassAlpha * 0.92f)))
            )
        } else {
            Brush.linearGradient(
                listOf(Color(0xFF212442).copy(alpha = glassAlpha), Color(0xFF171930).copy(alpha = (glassAlpha * 0.92f)))
            )
        }
    }
    val rimBrush = remember(palette.isDark, borderColor) {
        val mid = borderColor ?: palette.cardBorder
        Brush.linearGradient(
            listOf(
                if (palette.isDark) Color.White.copy(alpha = 0.20f) else Color.White,
                mid
            )
        )
    }

    Box(
        modifier = modifier
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 4.dp else 8.dp) else 0.dp,
                shadowColor = palette.purple.copy(alpha = 0.11f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(BorderStroke(1.dp, rimBrush), shape)
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
        content = content
    )
}

@Composable
fun HaloBrandHeader(
    hasPendingReminders: Boolean,
    onToggleTheme: () -> Unit = {},
    onLongPressThemeToggle: () -> Unit = {},
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit
) {
    val palette = LocalHaloColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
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
                    .size(40.dp)
                    .then(
                        if (resolved.shadowsEnabled) {
                            Modifier.shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(13.dp),
                                ambientColor = palette.purple.copy(alpha = 0.35f),
                                spotColor = palette.purple.copy(alpha = 0.35f)
                            )
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(palette.blue, palette.purple))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "Executing",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Habit Tracker",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HaloCircleActionButton(
                icon = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = if (palette.isDark) {
                    "Switch to Light mode. Long press to open Appearance Studio"
                } else {
                    "Switch to Dark mode. Long press to open Appearance Studio"
                },
                onClick = {
                    haptics.segmentSwitch()
                    onToggleTheme()
                },
                onLongClick = {
                    haptics.segmentSwitch()
                    onLongPressThemeToggle()
                }
            )
            HaloCircleActionButton(
                icon = Icons.Outlined.Search,
                contentDescription = "Search habits",
                onClick = onSearchClick
            )
            Box {
                HaloCircleActionButton(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = "Reminders",
                    onClick = onBellClick
                )
                if (hasPendingReminders) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = 6.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HaloCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val palette = LocalHaloColors.current
    val resolved = ExecutingTheme.resolved
    Box(
        modifier = Modifier
            .size(38.dp)
            .outwardGlassShadow(
                cornerRadius = 19.dp,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 4.dp else 6.dp) else 0.dp,
                shadowColor = palette.purple.copy(alpha = 0.12f)
            )
            .clip(CircleShape)
            .background(if (resolved.liteMode) palette.cardBg.copy(alpha = 1f) else palette.cardBg)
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
            tint = palette.inkPrimary,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun HaloProgressRing(
    progress: Float,
    percentText: String,
    countText: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 74.dp,
    strokeWidth: Dp = 8.dp
) {
    val palette = LocalHaloColors.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "haloRing"
    )
    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = strokeWidth.toPx()
            val inset = s / 2f
            val arcSize = Size(size.width - s, size.height - s)
            drawArc(
                color = palette.lavenderSoft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = s, cap = StrokeCap.Round)
            )
            if (animated > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(palette.blue, palette.purple, Color(0xFFA78BFA), palette.blue)
                    ),
                    startAngle = -90f,
                    sweepAngle = animated * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = s, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = percentText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                ),
                color = palette.inkPrimary
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.inkSecondary
            )
        }
    }
}

@Composable
fun HaloStreakBanner(
    streakDays: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (resolved.shadowsEnabled) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = Color(0xFF6B4EFF).copy(alpha = 0.28f),
                        spotColor = Color(0xFF6B4EFF).copy(alpha = 0.28f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF6855FF), Color(0xFF7B57FF), Color(0xFF8C6DFF))
                )
            )
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
    ) {
        // Snow-capped mountain peak + orange summit flag illustration on right (matches Reference Image 1)
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .width(126.dp)
                .height(80.dp)
        ) {
            val w = size.width
            val h = size.height

            val back = Path().apply {
                moveTo(w * 0.05f, h)
                lineTo(w * 0.34f, h * 0.56f)
                lineTo(w * 0.56f, h * 0.78f)
                lineTo(w * 0.76f, h * 0.26f)
                lineTo(w, h * 0.72f)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = back,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f))
                )
            )

            // Snow cap
            val cap = Path().apply {
                moveTo(w * 0.76f, h * 0.26f)
                lineTo(w * 0.67f, h * 0.44f)
                lineTo(w * 0.74f, h * 0.41f)
                lineTo(w * 0.80f, h * 0.46f)
                lineTo(w * 0.85f, h * 0.43f)
                close()
            }
            drawPath(path = cap, color = Color.White.copy(alpha = 0.82f))

            // Summit flagpole + orange flag
            val px = w * 0.76f
            val py = h * 0.26f
            drawLine(
                color = Color.White,
                start = Offset(px, py),
                end = Offset(px, py - h * 0.22f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            val flag = Path().apply {
                moveTo(px, py - h * 0.22f)
                lineTo(px + w * 0.12f, py - h * 0.16f)
                lineTo(px, py - h * 0.10f)
                close()
            }
            drawPath(path = flag, color = Color(0xFFFF9529))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 98.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFC145))
                    .border(2.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (streakDays > 0) "$streakDays-Day Streak!" else "Start Your Streak!",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    ),
                    color = Color.White
                )
                Text(
                    text = if (streakDays >= 7) "You're building a real habit. Keep going!"
                    else "Small daily wins compound into lasting habits.",
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        }
    }
}

@Composable
fun HaloBottomNavBar(
    currentTab: HaloTab,
    onSelectTab: (HaloTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalHaloColors.current
    val tabs = HaloTab.entries
    val items = remember(tabs) {
        tabs.map { EditionNavItem(it.label, it.selectedIcon, it.unselectedIcon) }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0),
        onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
        containerColor = if (useExternalGlassSurface) Color.Transparent else palette.cardBg,
        containerBorderColor = if (useExternalGlassSurface) Color.Transparent else palette.cardBorder,
        lensFillBrush = Brush.verticalGradient(
            listOf(palette.purple.copy(alpha = 0.16f), palette.blue.copy(alpha = 0.10f))
        ),
        lensBorderBrush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = if (palette.isDark) 0.25f else 0.85f), palette.purple.copy(alpha = 0.28f))
        ),
        activeContentColor = palette.purple,
        inactiveContentColor = palette.inkSecondary,
        containerCornerRadius = 999.dp,
        lensCornerRadius = 999.dp,
        horizontalMargin = 18.dp,
        verticalMargin = 10.dp,
        navHeight = 64.dp,
        shadowElevation = 0.dp,
        iconSize = 20.dp,
        labelFontSize = 10.5.sp,
        hostedInExternalPill = useExternalGlassSurface,
        onInteractionChanged = onInteractionChanged
    )
}

@Composable
fun HaloCenterAddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHaloColors.current
    val resolved = ExecutingTheme.resolved
    Box(
        modifier = modifier
            .size(52.dp)
            .then(
                if (resolved.shadowsEnabled) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = palette.purple.copy(alpha = 0.45f),
                        spotColor = palette.purple.copy(alpha = 0.45f)
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(palette.blue, palette.purple)))
            .border(2.dp, Color.White.copy(alpha = if (palette.isDark) 0.25f else 0.90f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "New Habit",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

data class HaloHabitVisual(
    val icon: ImageVector,
    val tint: Color,
    val tileBg: Color
)

@Composable
fun haloHabitVisual(iconKey: String, colorKey: String): HaloHabitVisual {
    val palette = LocalHaloColors.current
    val k = iconKey.lowercase()
    val tint = when (colorKey.lowercase()) {
        "rose", "pink", "coral" -> Color(0xFFEC4899)
        "sky", "blue" -> Color(0xFF2563EB)
        "cyan", "water" -> Color(0xFF0EA5E9)
        "violet", "purple", "indigo" -> Color(0xFF7C3AED)
        "emerald", "green" -> Color(0xFF10B981)
        "amber", "orange", "gold" -> Color(0xFFF59E0B)
        else -> when {
            "fitness" in k || "workout" in k || "gym" in k -> Color(0xFFEC4899)
            "read" in k || "book" in k -> Color(0xFF2563EB)
            "water" in k -> Color(0xFF0EA5E9)
            "code" in k || "laptop" in k -> Color(0xFF7C3AED)
            else -> palette.purple
        }
    }
    val tileBg = if (palette.isDark) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.12f)
    val icon = when {
        "fitness" in k || "workout" in k || "gym" in k -> Icons.Outlined.FitnessCenter
        "read" in k || "book" in k -> Icons.Outlined.AutoStories
        "water" in k -> Icons.Outlined.WaterDrop
        "code" in k || "laptop" in k -> Icons.Outlined.Code
        "sleep" in k -> Icons.Outlined.Bedtime
        "mind" in k -> Icons.Outlined.SelfImprovement
        "journal" in k || "write" in k -> Icons.Outlined.EditNote
        else -> Icons.Outlined.Bolt
    }
    return HaloHabitVisual(icon = icon, tint = tint, tileBg = tileBg)
}

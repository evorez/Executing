package com.evorez.executing.ui.screens.glacier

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow
import com.evorez.executing.ui.navigation.EditionNavItem
import com.evorez.executing.ui.navigation.EditionSlidingNavBar
import com.evorez.executing.ui.theme.ExecutingTheme

data class GlacierPalette(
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
    val blueBright: Color,
    val iceSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val orange: Color,
    val gold: Color,
    val divider: Color
)

fun buildGlacierPalette(darkMode: Boolean): GlacierPalette = if (!darkMode) {
    GlacierPalette(
        isDark = false,
        bgTop = Color(0xFFDCE7FF),
        bgMid = Color(0xFFEDF3FF),
        bgBottom = Color(0xFFF6F9FF),
        cardBg = Color(0xF5FFFFFF),
        cardSoft = Color(0xFFEAF1FF),
        cardBorder = Color(0xFFD7E4FF),
        inkPrimary = Color(0xFF0E172E),
        inkSecondary = Color(0xFF53617D),
        inkMuted = Color(0xFF8C98B2),
        blue = Color(0xFF1B5CFF),
        blueBright = Color(0xFF3B82F6),
        iceSoft = Color(0xFFE1EBFF),
        emerald = Color(0xFF16A34A),
        emeraldSoft = Color(0xFFE2FAEC),
        orange = Color(0xFFF97316),
        gold = Color(0xFFF59E0B),
        divider = Color(0xFFE2ECFF)
    )
} else {
    GlacierPalette(
        isDark = true,
        bgTop = Color(0xFF0B142B),
        bgMid = Color(0xFF0D1833),
        bgBottom = Color(0xFF0A1124),
        cardBg = Color(0xE813203F),
        cardSoft = Color(0xFF1B2B52),
        cardBorder = Color(0xFF283D6E),
        inkPrimary = Color(0xFFF2F7FF),
        inkSecondary = Color(0xFFB3C3E6),
        inkMuted = Color(0xFF7488B2),
        blue = Color(0xFF3B82F6),
        blueBright = Color(0xFF60A5FA),
        iceSoft = Color(0xFF1A2D57),
        emerald = Color(0xFF22C55E),
        emeraldSoft = Color(0xFF133627),
        orange = Color(0xFFFB923C),
        gold = Color(0xFFFBBF24),
        divider = Color(0xFF233663)
    )
}

val LocalGlacierColors = compositionLocalOf { buildGlacierPalette(false) }
val LocalGlacierBottomClearance = compositionLocalOf { 112.dp }

enum class GlacierTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    HABITS("Habits", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    INSIGHTS("Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    CALENDAR("Calendar", Icons.Rounded.CalendarToday, Icons.Outlined.CalendarToday),
    MORE("More", Icons.Rounded.GridView, Icons.Outlined.GridView)
}

@Composable
fun GlacierFrostBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlacierColors.current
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
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom)))
    ) {
        // Cool periwinkle & ice-blue geometric waves matching Reference Image 3
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val upperCurve = Path().apply {
                moveTo(w * 0.45f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.34f)
                cubicTo(w * 0.64f, h * 0.28f, w * 0.50f, h * 0.14f, w * 0.45f, 0f)
                close()
            }
            drawPath(
                path = upperCurve,
                brush = Brush.radialGradient(
                    colors = if (!palette.isDark) {
                        listOf(Color(0x99B6CEFF), Color(0x22DCE7FF))
                    } else {
                        listOf(Color(0x551D4ED8), Color(0x000B142B))
                    },
                    center = Offset(w * 0.9f, h * 0.14f),
                    radius = w * 0.72f
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (!palette.isDark) {
                        listOf(Color(0x70C6DAFF), Color.Transparent)
                    } else {
                        listOf(Color(0x382563EB), Color.Transparent)
                    },
                    center = Offset(w * 0.12f, h * 0.78f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.12f, h * 0.78f),
                radius = w * 0.65f
            )
        }
        content()
    }
}

@Composable
fun GlacierCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tint: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlacierColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)
    val border = borderColor ?: palette.cardBorder

    if (resolved.liteMode || !resolved.glassEnabled) {
        val solidColor = tint ?: if (!palette.isDark) Color.White else Color(0xFF13203F)
        Surface(
            modifier = modifier
                .clip(shape)
                .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
            shape = shape,
            color = solidColor,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, border)
        ) {
            Box(content = content)
        }
        return
    }

    val glassAlpha = resolved.effectiveTransparency.coerceIn(0.42f, 0.99f)
    val bg = (tint ?: palette.cardBg).let { c -> c.copy(alpha = (c.alpha * glassAlpha).coerceIn(0.38f, 0.98f)) }

    Box(
        modifier = modifier
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 4.dp else 7.dp) else 0.dp,
                shadowColor = palette.blue.copy(alpha = 0.09f)
            )
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, border), shape)
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlacierBrandHeader(
    hasPendingReminders: Boolean,
    onToggleTheme: () -> Unit = {},
    onLongPressThemeToggle: () -> Unit = {},
    onBellClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val palette = LocalGlacierColors.current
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
                            Modifier.shadow(8.dp, RoundedCornerShape(13.dp), ambientColor = palette.blue.copy(alpha = 0.32f))
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(palette.blue, palette.blueBright))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    text = "Habit Tracker",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Build better routines",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.iceSoft)
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .combinedClickable(
                        onClick = {
                            haptics.segmentSwitch()
                            onToggleTheme()
                        },
                        onLongClick = {
                            haptics.segmentSwitch()
                            onLongPressThemeToggle()
                        }
                    )
                    .semantics {
                        contentDescription = if (palette.isDark) {
                            "Switch to Light mode. Long press to open Appearance Studio"
                        } else {
                            "Switch to Dark mode. Long press to open Appearance Studio"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBellClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Reminders", tint = palette.inkPrimary, modifier = Modifier.size(22.dp))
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
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.iceSoft)
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile", tint = palette.blue, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
fun GlacierBottomNavBar(
    currentTab: GlacierTab,
    onSelectTab: (GlacierTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalGlacierColors.current
    val tabs = GlacierTab.entries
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
            listOf(palette.blue.copy(alpha = 0.16f), palette.blueBright.copy(alpha = 0.10f))
        ),
        lensBorderBrush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = if (palette.isDark) 0.25f else 0.85f), palette.blue.copy(alpha = 0.28f))
        ),
        activeContentColor = palette.blue,
        inactiveContentColor = palette.inkSecondary,
        containerCornerRadius = 999.dp,
        lensCornerRadius = 999.dp,
        horizontalMargin = 18.dp,
        verticalMargin = 10.dp,
        navHeight = 64.dp,
        shadowElevation = 0.dp,
        iconSize = 19.dp,
        labelFontSize = 10.sp,
        hostedInExternalPill = useExternalGlassSurface,
        onInteractionChanged = onInteractionChanged
    )
}

@Composable
fun GlacierFloatingAddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlacierColors.current
    val resolved = ExecutingTheme.resolved
    Box(
        modifier = modifier
            .size(54.dp)
            .then(
                if (resolved.shadowsEnabled) {
                    Modifier.shadow(12.dp, CircleShape, ambientColor = palette.blue.copy(alpha = 0.45f))
                } else Modifier
            )
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(palette.blue, palette.blueBright)))
            .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.Add, contentDescription = "Add Habit", tint = Color.White, modifier = Modifier.size(28.dp))
    }
}

data class GlacierHabitVisual(
    val icon: ImageVector,
    val tint: Color,
    val tileBg: Color
)

@Composable
fun glacierHabitVisual(iconKey: String, colorKey: String): GlacierHabitVisual {
    val palette = LocalGlacierColors.current
    val k = iconKey.lowercase()
    val tint = when (colorKey.lowercase()) {
        "violet", "purple" -> Color(0xFF6366F1)
        "blue", "sky" -> Color(0xFF1B5CFF)
        "cyan", "water" -> Color(0xFF0EA5E9)
        "rose", "pink" -> Color(0xFFEC4899)
        "amber", "orange" -> Color(0xFFF59E0B)
        "emerald", "green" -> Color(0xFF10B981)
        else -> when {
            "fitness" in k || "workout" in k -> Color(0xFF5B5CE6)
            "read" in k || "book" in k -> Color(0xFF1B5CFF)
            "water" in k -> Color(0xFF0EA5E9)
            "code" in k || "laptop" in k -> Color(0xFF4F46E5)
            else -> palette.blue
        }
    }
    val tileBg = if (palette.isDark) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.12f)
    val icon = when {
        "fitness" in k || "workout" in k -> Icons.Outlined.FitnessCenter
        "read" in k || "book" in k -> Icons.Outlined.AutoStories
        "water" in k -> Icons.Outlined.WaterDrop
        "code" in k || "laptop" in k -> Icons.Outlined.Code
        "sleep" in k -> Icons.Outlined.Bedtime
        "mind" in k -> Icons.Outlined.SelfImprovement
        "journal" in k || "write" in k -> Icons.Outlined.EditNote
        else -> Icons.Outlined.AutoAwesome
    }
    return GlacierHabitVisual(icon = icon, tint = tint, tileBg = tileBg)
}

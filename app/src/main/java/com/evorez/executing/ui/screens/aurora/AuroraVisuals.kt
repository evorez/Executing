package com.evorez.executing.ui.screens.aurora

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class AuroraColors(
    val isDark: Boolean,
    val canvasBg: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val heroTop: Color,
    val heroBottom: Color,
    val purplePrimary: Color,
    val purpleMid: Color,
    val purpleSoft: Color,
    val purpleRingTrack: Color,
    val purpleRingActive: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val flameOrange: Color,
    val flameSoft: Color,
    val successGreen: Color,
    val successSoft: Color,
    val goldLaurel: Color,
    val navBg: Color
)

fun auroraColorsFor(isDark: Boolean): AuroraColors = if (!isDark) {
    AuroraColors(
        isDark = false,
        canvasBg = Color(0xFFF4F1FA),
        cardBg = Color(0xFFFFFFFF),
        cardSoft = Color(0xFFF6F3FC),
        cardBorder = Color(0xFFE7E1F4),
        heroTop = Color(0xFF5D42A6),
        heroBottom = Color(0xFF432E7C),
        purplePrimary = Color(0xFF6B3DF5),
        purpleMid = Color(0xFF7D55FA),
        purpleSoft = Color(0xFFEDE7FE),
        purpleRingTrack = Color(0xFF7E66C2),
        purpleRingActive = Color(0xFFC9A6FF),
        inkPrimary = Color(0xFF19152E),
        inkSecondary = Color(0xFF635D7C),
        inkMuted = Color(0xFF948DA9),
        flameOrange = Color(0xFFFF8A2B),
        flameSoft = Color(0xFFFFF1E4),
        successGreen = Color(0xFF16A34A),
        successSoft = Color(0xFFDCFCE7),
        goldLaurel = Color(0xFFD99B4E),
        navBg = Color(0xFFFDFCFF)
    )
} else {
    AuroraColors(
        isDark = true,
        canvasBg = Color(0xFF0D0A18),
        cardBg = Color(0xFF18132B),
        cardSoft = Color(0xFF211A3A),
        cardBorder = Color(0xFF332956),
        heroTop = Color(0xFF6345B5),
        heroBottom = Color(0xFF392670),
        purplePrimary = Color(0xFF966BFF),
        purpleMid = Color(0xFF8355F7),
        purpleSoft = Color(0xFF2B214A),
        purpleRingTrack = Color(0xFF4C3A85),
        purpleRingActive = Color(0xFFD5B7FF),
        inkPrimary = Color(0xFFF5F2FD),
        inkSecondary = Color(0xFFBEB7D9),
        inkMuted = Color(0xFF877FA8),
        flameOrange = Color(0xFFFF9F43),
        flameSoft = Color(0xFF332115),
        successGreen = Color(0xFF34D399),
        successSoft = Color(0xFF133325),
        goldLaurel = Color(0xFFE6AC5D),
        navBg = Color(0xFF161127)
    )
}

val LocalAuroraColors = compositionLocalOf { auroraColorsFor(false) }

enum class AuroraTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarToday),
    STATS("Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun AuroraSunriseBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalAuroraColors.current
    val resolved = ExecutingTheme.resolved
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val headerH = minOf(h, 250.dp.toPx())

        drawRect(color = palette.canvasBg)
        if (resolved.liteMode || !resolved.illustrationsEnabled) return@Canvas

        // Pastel sunrise (Light) or deep twilight aurora (Dark)
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (!palette.isDark) {
                    listOf(Color(0xFFEAE3F8), Color(0xFFF5ECEB), palette.canvasBg)
                } else {
                    listOf(Color(0xFF241748), Color(0xFF1A1233), palette.canvasBg)
                },
                startY = 0f,
                endY = headerH
            ),
            size = androidx.compose.ui.geometry.Size(w, headerH)
        )

        // Horizon glow
        val sunCenter = Offset(w * 0.78f, headerH * 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (!palette.isDark) {
                    listOf(
                        Color(0xFFFFF4D9).copy(alpha = 0.95f),
                        Color(0xFFFDE0C8).copy(alpha = 0.50f),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        Color(0xFF966BFF).copy(alpha = 0.38f),
                        Color(0xFFE88A96).copy(alpha = 0.16f),
                        Color.Transparent
                    )
                },
                center = sunCenter,
                radius = headerH * 0.55f
            ),
            radius = headerH * 0.55f,
            center = sunCenter
        )

        val farPath = Path().apply {
            moveTo(0f, headerH * 0.78f)
            cubicTo(w * 0.22f, headerH * 0.55f, w * 0.42f, headerH * 0.68f, w * 0.64f, headerH * 0.48f)
            cubicTo(w * 0.80f, headerH * 0.36f, w * 0.92f, headerH * 0.48f, w, headerH * 0.56f)
            lineTo(w, headerH)
            lineTo(0f, headerH)
            close()
        }
        drawPath(
            path = farPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (!palette.isDark) Color(0xFFD6CBEF) else Color(0xFF2E1F59)).copy(alpha = 0.65f),
                    palette.canvasBg
                ),
                startY = headerH * 0.36f,
                endY = headerH
            )
        )

        val nearPath = Path().apply {
            moveTo(0f, headerH * 0.88f)
            cubicTo(w * 0.25f, headerH * 0.72f, w * 0.52f, headerH * 0.78f, w * 0.76f, headerH * 0.60f)
            cubicTo(w * 0.88f, headerH * 0.52f, w * 0.95f, headerH * 0.60f, w, headerH * 0.66f)
            lineTo(w, headerH)
            lineTo(0f, headerH)
            close()
        }
        drawPath(
            path = nearPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (!palette.isDark) Color(0xFFC5B6E8) else Color(0xFF221642)).copy(alpha = 0.52f),
                    palette.canvasBg
                ),
                startY = headerH * 0.52f,
                endY = headerH
            )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroraTopBrandBar(
    isDark: Boolean,
    hasNotificationAlert: Boolean,
    onToggleDarkMode: () -> Unit,
    onLongPressThemeToggle: () -> Unit = {},
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val palette = LocalAuroraColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .executingTopSafePadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(20.dp)
                        .rotate(18f)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFAA8DFF), palette.purplePrimary))
                        )
                )
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(20.dp)
                        .rotate(18f)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.verticalGradient(listOf(palette.purplePrimary, palette.heroBottom))
                        )
                )
            }
            Text(
                text = "Aurora",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = palette.inkPrimary
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = palette.purpleSoft
            ) {
                Text(
                    text = "EXECUTING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.purplePrimary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .outwardGlassShadow(
                        cornerRadius = 19.dp,
                        elevation = if (resolved.shadowsEnabled) 2.dp else 0.dp,
                        shadowColor = Color(0x14000000)
                    )
                    .clip(CircleShape)
                    .background(if (resolved.liteMode) palette.cardBg else palette.cardBg.copy(alpha = 0.88f))
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .combinedClickable(
                        onClick = onToggleDarkMode,
                        onLongClick = {
                            haptics.segmentSwitch()
                            onLongPressThemeToggle()
                        }
                    )
                    .semantics {
                        contentDescription = if (isDark) {
                            "Switch to Light mode. Long press to open Appearance Studio"
                        } else {
                            "Switch to Dark mode. Long press to open Appearance Studio"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = null,
                    tint = if (isDark) palette.flameOrange else palette.purplePrimary,
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .outwardGlassShadow(
                        cornerRadius = 19.dp,
                        elevation = if (resolved.shadowsEnabled) 2.dp else 0.dp,
                        shadowColor = Color(0x14000000)
                    )
                    .clip(CircleShape)
                    .background(if (resolved.liteMode) palette.cardBg else palette.cardBg.copy(alpha = 0.88f))
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .clickable(onClick = onNotificationsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(19.dp)
                )
                if (hasNotificationAlert) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-8).dp, y = 8.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.purplePrimary)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .outwardGlassShadow(
                        cornerRadius = 19.dp,
                        elevation = if (resolved.shadowsEnabled) 2.dp else 0.dp,
                        shadowColor = Color(0x14000000)
                    )
                    .clip(CircleShape)
                    .background(if (resolved.liteMode) palette.cardBg else palette.cardBg.copy(alpha = 0.88f))
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun AuroraCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalAuroraColors.current
    val resolved = ExecutingTheme.resolved
    val themeColors = ExecutingTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val cardColor = when {
        resolved.liteMode || !resolved.glassEnabled -> palette.cardBg.copy(alpha = 1f)
        else -> palette.cardBg.copy(alpha = resolved.effectiveTransparency.coerceIn(0.45f, 0.99f))
    }
    val borderStroke = when {
        resolved.liteMode || !resolved.glassEnabled -> BorderStroke(1.dp, palette.cardBorder)
        else -> BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    themeColors.glassHighlight.copy(alpha = if (palette.isDark) 0.24f else 0.72f),
                    palette.cardBorder
                )
            )
        )
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .outwardGlassShadow(
                cornerRadius = 20.dp,
                elevation = if (resolved.shadowsEnabled && !palette.isDark) 3.dp else 0.dp,
                shadowColor = Color(0x14000000)
            )
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = cardColor,
        shadowElevation = 0.dp,
        border = borderStroke
    ) {
        content()
    }
}

data class AuroraCategoryStyle(
    val icon: ImageVector,
    val bgColor: Color,
    val iconTint: Color
)

fun auroraCategoryStyle(iconKey: String, category: String, isDark: Boolean = false): AuroraCategoryStyle {
    val k = "${iconKey.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k -> AuroraCategoryStyle(
            Icons.Outlined.WaterDrop,
            if (isDark) Color(0xFF0E293D) else Color(0xFFE6F3FF),
            if (isDark) Color(0xFF38BDF8) else Color(0xFF0EA5E9)
        )
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k -> AuroraCategoryStyle(
            Icons.Outlined.FitnessCenter,
            if (isDark) Color(0xFF3B1821) else Color(0xFFFFEAEB),
            if (isDark) Color(0xFFFB7185) else Color(0xFFEF4444)
        )
        "read" in k || "book" in k || "study" in k -> AuroraCategoryStyle(
            Icons.Outlined.AutoStories,
            if (isDark) Color(0xFF0E3124) else Color(0xFFE7F8EF),
            if (isDark) Color(0xFF34D399) else Color(0xFF10B981)
        )
        "medit" in k || "mind" in k || "breath" in k -> AuroraCategoryStyle(
            Icons.Outlined.SelfImprovement,
            if (isDark) Color(0xFF281D47) else Color(0xFFF1EAFE),
            if (isDark) Color(0xFFA78BFA) else Color(0xFF8B5CF6)
        )
        "journal" in k || "write" in k || "note" in k -> AuroraCategoryStyle(
            Icons.Outlined.EditNote,
            if (isDark) Color(0xFF281D47) else Color(0xFFF1EAFE),
            if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        )
        "sleep" in k || "night" in k || "rest" in k -> AuroraCategoryStyle(
            Icons.Outlined.Nightlight,
            if (isDark) Color(0xFF382912) else Color(0xFFFFF5DC),
            if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        )
        "code" in k || "dev" in k || "build" in k -> AuroraCategoryStyle(
            Icons.Outlined.Code,
            if (isDark) Color(0xFF132645) else Color(0xFFE8F0FE),
            if (isDark) Color(0xFF60A5FA) else Color(0xFF3B82F6)
        )
        "work" in k || "deep" in k || "focus" in k -> AuroraCategoryStyle(
            Icons.Outlined.WorkOutline,
            if (isDark) Color(0xFF17224B) else Color(0xFFE8F0FE),
            if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
        )
        "energy" in k || "habit" in k || "discipline" in k -> AuroraCategoryStyle(
            Icons.Outlined.Bolt,
            if (isDark) Color(0xFF2B214A) else Color(0xFFEDE7FE),
            if (isDark) Color(0xFFA78BFA) else Color(0xFF6B3DF5)
        )
        else -> AuroraCategoryStyle(
            Icons.Outlined.CheckCircle,
            if (isDark) Color(0xFF2B214A) else Color(0xFFEDE7FE),
            if (isDark) Color(0xFFA78BFA) else Color(0xFF6B3DF5)
        )
    }
}

@Composable
fun AuroraCategoryTile(
    iconKey: String,
    category: String,
    size: Dp = 42.dp
) {
    val palette = LocalAuroraColors.current
    val style = remember(iconKey, category, palette.isDark) {
        auroraCategoryStyle(iconKey, category, palette.isDark)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(style.bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = style.iconTint,
            modifier = Modifier.size((size.value * 0.50f).dp)
        )
    }
}

@Composable
fun AuroraHeroRing(
    progress: Float,
    centerLabel: String,
    subLabel: String,
    size: Dp = 96.dp
) {
    val palette = LocalAuroraColors.current
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = palette.purpleRingTrack.copy(alpha = 0.55f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFFD5B7FF), Color(0xFF9F7AEA), Color(0xFFD5B7FF))
                ),
                startAngle = -90f,
                sweepAngle = (progress.coerceIn(0f, 1f) * 360f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f)
            )
        }
    }
}

@Composable
fun AuroraLaurelCrestBadge(days: Int, modifier: Modifier = Modifier) {
    val palette = LocalAuroraColors.current
    Box(
        modifier = modifier.size(54.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val wreathRadius = size.minDimension * 0.43f

            for (side in listOf(-1f, 1f)) {
                for (i in 0..4) {
                    val angleDeg = 125f + i * 24f
                    val rad = (angleDeg * PI / 180.0).toFloat()
                    val lx = cx + side * cos(rad) * wreathRadius * -0.95f
                    val ly = cy + sin(rad) * wreathRadius * 0.88f
                    drawCircle(
                        color = palette.goldLaurel,
                        radius = 2.6.dp.toPx(),
                        center = Offset(lx, ly)
                    )
                }
            }

            val hexPath = Path()
            val r = size.minDimension * 0.34f
            for (i in 0 until 6) {
                val angle = ((60 * i - 90) * PI / 180.0).toFloat()
                val px = cx + r * cos(angle)
                val py = cy + r * sin(angle)
                if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
            }
            hexPath.close()
            drawPath(
                path = hexPath,
                brush = Brush.verticalGradient(listOf(palette.purpleMid, palette.heroBottom))
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$days",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                    lineHeight = 14.sp
                ),
                color = Color.White
            )
            Text(
                text = "days",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
fun AuroraBottomNavBar(
    selectedTab: AuroraTab,
    onSelectTab: (AuroraTab) -> Unit,
    modifier: Modifier = Modifier,
    hostedInExternalPill: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalAuroraColors.current
    val tabs = AuroraTab.entries
    val items = remember(tabs) {
        tabs.map { EditionNavItem(it.label, it.selectedIcon, it.unselectedIcon) }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
        onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
        containerColor = palette.navBg,
        containerBorderColor = palette.cardBorder,
        lensFillBrush = SolidColor(palette.purpleSoft),
        lensBorderBrush = SolidColor(palette.purplePrimary.copy(alpha = 0.28f)),
        activeContentColor = palette.purplePrimary,
        inactiveContentColor = palette.inkSecondary,
        containerCornerRadius = 999.dp,
        lensCornerRadius = 999.dp,
        horizontalMargin = 18.dp,
        verticalMargin = 10.dp,
        navHeight = 64.dp,
        shadowElevation = if (palette.isDark) 6.dp else 10.dp,
        iconSize = 20.dp,
        labelFontSize = 10.5.sp,
        hostedInExternalPill = hostedInExternalPill,
        onInteractionChanged = onInteractionChanged,
        modifier = modifier
    )
}

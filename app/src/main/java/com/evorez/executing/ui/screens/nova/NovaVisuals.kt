package com.evorez.executing.ui.screens.nova

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow
import com.evorez.executing.ui.navigation.EditionNavItem
import com.evorez.executing.ui.navigation.EditionSlidingNavBar
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class NovaPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glassBg: Color,
    val glassSoft: Color,
    val glassBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val purple: Color,
    val indigo: Color,
    val orange: Color,
    val coral: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val violetSoft: Color,
    val divider: Color
)

fun buildNovaPalette(darkMode: Boolean): NovaPalette = if (!darkMode) {
    NovaPalette(
        isDark = false,
        bgTop = Color(0xFF3E18C9),
        bgMid = Color(0xFFDAD2FF),
        bgBottom = Color(0xFFE7E2FF),
        glassBg = Color(0xDCFFFFFF),
        glassSoft = Color(0xCCEEF0FF),
        glassBorder = Color(0xE6FFFFFF),
        inkPrimary = Color(0xFF151426),
        inkSecondary = Color(0xFF565373),
        inkMuted = Color(0xFF8C89A6),
        purple = Color(0xFF6B3DF5),
        indigo = Color(0xFF4F46E5),
        orange = Color(0xFFFF6D28),
        coral = Color(0xFFFF5247),
        emerald = Color(0xFF14B852),
        emeraldSoft = Color(0xFFDDFCE8),
        violetSoft = Color(0xFFEAE3FF),
        divider = Color(0x66C7BFEA)
    )
} else {
    NovaPalette(
        isDark = true,
        bgTop = Color(0xFF1A0D4A),
        bgMid = Color(0xFF120E28),
        bgBottom = Color(0xFF17102E),
        glassBg = Color(0xCC221B42),
        glassSoft = Color(0xBF2C2454),
        glassBorder = Color(0x48FFFFFF),
        inkPrimary = Color(0xFFF8F6FF),
        inkSecondary = Color(0xFFC6BEE6),
        inkMuted = Color(0xFF887FB0),
        purple = Color(0xFF8B5CF6),
        indigo = Color(0xFF6366F1),
        orange = Color(0xFFFF7A3B),
        coral = Color(0xFFFF6B5B),
        emerald = Color(0xFF22C55E),
        emeraldSoft = Color(0xFF153827),
        violetSoft = Color(0xFF2E2459),
        divider = Color(0x4D4B3D80)
    )
}

val LocalNovaColors = compositionLocalOf { buildNovaPalette(false) }
val LocalNovaBottomClearance = compositionLocalOf { 112.dp }

enum class NovaTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    PROGRESS("Progress", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    GOALS("Goals", Icons.Rounded.Flag, Icons.Outlined.Flag),
    MORE("More", Icons.Rounded.GridView, Icons.Outlined.GridView)
}

@Composable
fun NovaAuraBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalNovaColors.current
    val resolved = ExecutingTheme.resolved
    if (resolved.liteMode || !resolved.illustrationsEnabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bgBottom)
        ) {
            content()
        }
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(palette.bgMid, palette.bgBottom))
            )
    ) {
        // Bold purple + glowing orange wave aurora matching Reference Image 2
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top vibrant royal-purple to indigo wave region
            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.44f)
                cubicTo(
                    w * 0.72f, h * 0.49f,
                    w * 0.34f, h * 0.39f,
                    0f, h * 0.47f
                )
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.linearGradient(
                    colors = if (!palette.isDark) {
                        listOf(Color(0xFF3914B8), Color(0xFF5D34EC), Color(0xFF7C4DFF))
                    } else {
                        listOf(Color(0xFF1D0D5A), Color(0xFF341A8A), Color(0xFF4725A8))
                    },
                    start = Offset(0f, 0f),
                    end = Offset(w, h * 0.42f)
                )
            )

            // Sweeping sunset orange wave across upper-right (matches Reference Image 2)
            val orangeWave = Path().apply {
                moveTo(w * 0.28f, h * 0.36f)
                cubicTo(
                    w * 0.44f, h * 0.16f,
                    w * 0.78f, h * 0.12f,
                    w * 1.05f, h * 0.18f
                )
                lineTo(w * 1.05f, h * 0.42f)
                cubicTo(
                    w * 0.76f, h * 0.46f,
                    w * 0.44f, h * 0.38f,
                    w * 0.28f, h * 0.36f
                )
                close()
            }
            drawPath(
                path = orangeWave,
                brush = Brush.linearGradient(
                    colors = if (!palette.isDark) {
                        listOf(Color(0xFFFA8231), Color(0xFFFFA552), Color(0xFFFF6D28))
                    } else {
                        listOf(Color(0xFF9C4015), Color(0xFFD96426), Color(0xFF7B2818))
                    },
                    start = Offset(w * 0.4f, h * 0.15f),
                    end = Offset(w, h * 0.38f)
                )
            )

            // Soft glowing lavender ambient waves in lower area
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (!palette.isDark) {
                        listOf(Color(0x66A78BFA), Color.Transparent)
                    } else {
                        listOf(Color(0x337C3AED), Color.Transparent)
                    },
                    center = Offset(w * 0.85f, h * 0.78f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.85f, h * 0.78f),
                radius = w * 0.55f
            )
        }
        content()
    }
}

@Composable
fun NovaGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tint: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalNovaColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)

    if (resolved.liteMode || !resolved.glassEnabled) {
        val solidColor = tint ?: if (!palette.isDark) Color.White else Color(0xFF1A1436)
        Surface(
            modifier = modifier
                .clip(shape)
                .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
            shape = shape,
            color = solidColor,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, borderColor ?: palette.glassBorder)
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
                listOf(Color.White.copy(alpha = glassAlpha), Color(0xFFF3F0FF).copy(alpha = (glassAlpha * 0.90f)))
            )
        } else {
            Brush.linearGradient(
                listOf(Color(0xFF28204D).copy(alpha = glassAlpha), Color(0xFF1A1436).copy(alpha = (glassAlpha * 0.92f)))
            )
        }
    }
    val rimBrush = remember(palette.isDark, borderColor) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.92f),
                borderColor ?: palette.glassBorder
            )
        )
    }

    Box(
        modifier = modifier
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 6.dp else 9.dp) else 0.dp,
                shadowColor = palette.purple.copy(alpha = 0.15f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(BorderStroke(1.dp, rimBrush), shape)
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NovaBrandHeader(
    profilePhotoPath: String,
    hasPendingReminders: Boolean,
    onToggleTheme: () -> Unit = {},
    onLongPressThemeToggle: () -> Unit = {},
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val palette = LocalNovaColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val onWaveBackdrop = !resolved.liteMode && resolved.illustrationsEnabled
    val headerPrimary = if (onWaveBackdrop) Color.White else palette.inkPrimary
    val headerSecondary = if (onWaveBackdrop) Color.White.copy(alpha = 0.80f) else palette.inkSecondary
    val actionSurfaceBg = if (onWaveBackdrop) Color.White.copy(alpha = 0.18f) else palette.glassBg.copy(alpha = 1f)
    val actionSurfaceBorder = if (onWaveBackdrop) Color.White.copy(alpha = 0.34f) else palette.glassBorder

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(profilePhotoPath) {
        avatarBitmap = if (profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(profilePhotoPath) }
        } else null
    }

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
                            Modifier.shadow(8.dp, RoundedCornerShape(13.dp), ambientColor = Color.Black.copy(alpha = 0.3f))
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF7B61FF), Color(0xFF5145FF))))
                    .border(1.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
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
                    color = headerPrimary
                )
                Text(
                    text = "Habit Tracker",
                    style = MaterialTheme.typography.labelSmall,
                    color = headerSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(actionSurfaceBg)
                    .border(1.dp, actionSurfaceBorder, CircleShape)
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
                    tint = headerPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = headerPrimary,
                modifier = Modifier.size(22.dp).clickable(onClick = onSearchClick)
            )
            Box(modifier = Modifier.clickable(onClick = onBellClick)) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Reminders",
                    tint = headerPrimary,
                    modifier = Modifier.size(22.dp)
                )
                if (hasPendingReminders) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-1).dp, y = 1.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(actionSurfaceBg)
                    .border(1.5.dp, actionSurfaceBorder, CircleShape)
                    .clickable(onClick = onAvatarClick),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(bitmap = avatarBitmap!!.asImageBitmap(), contentDescription = "Profile", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile", tint = headerPrimary, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
fun NovaProgressRing(
    progress: Float,
    percentText: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 104.dp,
    strokeWidth: Dp = 11.dp
) {
    val palette = LocalNovaColors.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "novaRing"
    )
    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = strokeWidth.toPx()
            val inset = s / 2f
            val arcSize = Size(size.width - s, size.height - s)
            drawArc(
                color = palette.emerald.copy(alpha = 0.14f),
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
                        listOf(Color(0xFF16C85A), Color(0xFF10A348), Color(0xFF34D399), Color(0xFF16C85A))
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
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp
                ),
                color = palette.inkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.inkSecondary
            )
        }
    }
}

@Composable
fun NovaBottomNavBar(
    currentTab: NovaTab,
    onSelectTab: (NovaTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalNovaColors.current
    val tabs = NovaTab.entries
    val items = remember(tabs) {
        tabs.map { EditionNavItem(it.label, it.selectedIcon, it.unselectedIcon) }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0),
        onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
        containerColor = if (useExternalGlassSurface) Color.Transparent else palette.glassBg,
        containerBorderColor = if (useExternalGlassSurface) Color.Transparent else palette.glassBorder,
        lensFillBrush = Brush.verticalGradient(
            listOf(palette.purple.copy(alpha = 0.18f), palette.indigo.copy(alpha = 0.10f))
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
fun NovaFloatingAddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .size(54.dp)
            .then(
                if (resolved.shadowsEnabled) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = shape,
                        ambientColor = Color(0xFF6B3DF5).copy(alpha = 0.48f),
                        spotColor = Color(0xFF6B3DF5).copy(alpha = 0.48f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF7B61FF), Color(0xFF5433FF))))
            .border(1.2.dp, Color.White.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.Add, contentDescription = "New Habit", tint = Color.White, modifier = Modifier.size(28.dp))
    }
}

data class NovaHabitVisual(
    val icon: ImageVector,
    val tint: Color,
    val tileBg: Color
)

@Composable
fun novaHabitVisual(iconKey: String, colorKey: String): NovaHabitVisual {
    val palette = LocalNovaColors.current
    val k = iconKey.lowercase()
    val tint = when (colorKey.lowercase()) {
        "rose", "pink", "coral" -> Color(0xFFEF4444)
        "sky", "blue" -> Color(0xFF2563EB)
        "cyan", "water" -> Color(0xFF0EA5E9)
        "violet", "purple", "indigo" -> Color(0xFF7C3AED)
        "emerald", "green" -> Color(0xFF16A34A)
        "amber", "orange" -> Color(0xFFF97316)
        else -> when {
            "fitness" in k || "workout" in k || "gym" in k -> Color(0xFFEF4444)
            "read" in k || "book" in k -> Color(0xFF2563EB)
            "water" in k -> Color(0xFF0EA5E9)
            "code" in k || "laptop" in k -> Color(0xFF7C3AED)
            else -> palette.purple
        }
    }
    val tileBg = if (palette.isDark) tint.copy(alpha = 0.24f) else tint.copy(alpha = 0.13f)
    val icon = when {
        "fitness" in k || "workout" in k || "gym" in k -> Icons.Outlined.FitnessCenter
        "read" in k || "book" in k -> Icons.Outlined.AutoStories
        "water" in k -> Icons.Outlined.WaterDrop
        "code" in k || "laptop" in k -> Icons.Outlined.Code
        "sleep" in k -> Icons.Outlined.Bedtime
        "mind" in k -> Icons.Outlined.SelfImprovement
        "journal" in k || "write" in k -> Icons.Outlined.EditNote
        else -> Icons.Outlined.AutoAwesome
    }
    return NovaHabitVisual(icon = icon, tint = tint, tileBg = tileBg)
}

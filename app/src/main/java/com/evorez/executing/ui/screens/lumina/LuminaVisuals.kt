package com.evorez.executing.ui.screens.lumina

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.AvatarImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LuminaPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val navBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val violet: Color,
    val violetSoft: Color,
    val indigo: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val orange: Color,
    val peachSoft: Color,
    val sky: Color,
    val pink: Color,
    val divider: Color
)

fun buildLuminaPalette(darkMode: Boolean): LuminaPalette = if (!darkMode) {
    LuminaPalette(
        isDark = false,
        bgTop = Color(0xFFEDE8FF),
        bgMid = Color(0xFFFBF5FF),
        bgBottom = Color(0xFFFFF4EC),
        cardBg = Color(0xEBFFFFFF),
        cardSoft = Color(0xFFF3EEFF),
        cardBorder = Color(0xFFE5DCFA),
        navBg = Color(0xF5FFFFFF),
        inkPrimary = Color(0xFF1A152E),
        inkSecondary = Color(0xFF5D5678),
        inkMuted = Color(0xFF968EB2),
        violet = Color(0xFF7C3AED),
        violetSoft = Color(0xFFEDE6FF),
        indigo = Color(0xFF6366F1),
        emerald = Color(0xFF16A34A),
        emeraldSoft = Color(0xFFE6FAEE),
        orange = Color(0xFFF97316),
        peachSoft = Color(0xFFFFF1E6),
        sky = Color(0xFF2563EB),
        pink = Color(0xFFEC4899),
        divider = Color(0xFFEAE3F8)
    )
} else {
    LuminaPalette(
        isDark = true,
        bgTop = Color(0xFF13102B),
        bgMid = Color(0xFF0E0C20),
        bgBottom = Color(0xFF171126),
        cardBg = Color(0xEB1B1736),
        cardSoft = Color(0xFF252047),
        cardBorder = Color(0xFF342D5C),
        navBg = Color(0xF515122B),
        inkPrimary = Color(0xFFF8F6FF),
        inkSecondary = Color(0xFFC2B9E0),
        inkMuted = Color(0xFF837BA6),
        violet = Color(0xFF8B5CF6),
        violetSoft = Color(0xFF2D2457),
        indigo = Color(0xFF818CF8),
        emerald = Color(0xFF22C55E),
        emeraldSoft = Color(0xFF153427),
        orange = Color(0xFFFB923C),
        peachSoft = Color(0xFF33211D),
        sky = Color(0xFF60A5FA),
        pink = Color(0xFFF472B6),
        divider = Color(0xFF2B244D)
    )
}

val LocalLuminaColors = compositionLocalOf { buildLuminaPalette(false) }

enum class LuminaTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Outlined.Home),
    CALENDAR("Calendar", Icons.Outlined.CalendarToday),
    INSIGHTS("Insights", Icons.Outlined.BarChart),
    FOCUS("Focus", Icons.Outlined.Adjust),
    PROFILE("Profile", Icons.Outlined.AccountCircle)
}

@Composable
fun LuminaSunriseBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLuminaColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(300.dp)) {
            val w = size.width
            val h = size.height

            // Warm pastel sunrise orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (!palette.isDark) {
                        listOf(
                            Color(0xCCFFE5A3),
                            Color(0x70FFD0B5),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color(0x558B5CF6),
                            Color(0x33F97316),
                            Color.Transparent
                        )
                    },
                    center = Offset(w * 0.68f, h * 0.44f),
                    radius = w * 0.45f
                ),
                center = Offset(w * 0.68f, h * 0.44f),
                radius = w * 0.45f
            )

            // Back pastel ridge
            val backRidge = Path().apply {
                moveTo(0f, h * 0.56f)
                lineTo(w * 0.18f, h * 0.40f)
                lineTo(w * 0.40f, h * 0.50f)
                lineTo(w * 0.64f, h * 0.34f)
                lineTo(w * 0.86f, h * 0.44f)
                lineTo(w, h * 0.36f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = backRidge,
                brush = Brush.verticalGradient(
                    if (!palette.isDark) {
                        listOf(Color(0x66C4B5FD), Color(0x00F6F2FF))
                    } else {
                        listOf(Color(0x554C3A85), Color(0x00120F28))
                    }
                )
            )

            // Front soft lavender ridge
            val frontRidge = Path().apply {
                moveTo(0f, h * 0.64f)
                lineTo(w * 0.28f, h * 0.49f)
                lineTo(w * 0.52f, h * 0.57f)
                lineTo(w * 0.78f, h * 0.43f)
                lineTo(w, h * 0.53f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = frontRidge,
                brush = Brush.verticalGradient(
                    if (!palette.isDark) {
                        listOf(Color(0x55DDD6FE), Color(0x00FAF5FF))
                    } else {
                        listOf(Color(0x443B2D6E), Color(0x00100D22))
                    }
                )
            )
        }
        content()
    }
}

@Composable
fun LuminaMiniMountainFlagArt(modifier: Modifier = Modifier) {
    val palette = LocalLuminaColors.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val back = Path().apply {
            moveTo(0f, h)
            lineTo(w * 0.34f, h * 0.48f)
            lineTo(w * 0.58f, h * 0.74f)
            lineTo(w * 0.76f, h * 0.24f)
            lineTo(w, h * 0.68f)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = back,
            brush = Brush.verticalGradient(
                listOf(palette.violet.copy(alpha = 0.42f), palette.violet.copy(alpha = 0.08f))
            )
        )

        val front = Path().apply {
            moveTo(w * 0.14f, h)
            lineTo(w * 0.48f, h * 0.58f)
            lineTo(w * 0.70f, h * 0.80f)
            lineTo(w * 0.88f, h * 0.56f)
            lineTo(w, h * 0.84f)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = front,
            brush = Brush.verticalGradient(
                listOf(palette.indigo.copy(alpha = 0.35f), Color.Transparent)
            )
        )

        // Summit flag on peak
        val peakX = w * 0.76f
        val peakY = h * 0.24f
        drawLine(
            color = palette.violet,
            start = Offset(peakX, peakY),
            end = Offset(peakX, peakY - h * 0.20f),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(peakX, peakY - h * 0.20f)
            lineTo(peakX + w * 0.10f, peakY - h * 0.14f)
            lineTo(peakX, peakY - h * 0.08f)
            close()
        }
        drawPath(path = flag, color = palette.violet)
    }
}

@Composable
fun LuminaGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tint: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLuminaColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = tint ?: palette.cardBg
    val border = borderColor ?: palette.cardBorder
    val baseMod = modifier
        .shadow(
            elevation = if (palette.isDark) 0.dp else 4.dp,
            shape = shape,
            ambientColor = palette.violet.copy(alpha = 0.08f),
            spotColor = palette.violet.copy(alpha = 0.08f)
        )
        .clip(shape)
        .background(bg)
        .border(BorderStroke(1.dp, border), shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = baseMod, content = content)
}

@Composable
fun LuminaTopHeader(
    profilePhotoPath: String,
    hasPendingReminders: Boolean,
    onBellClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val palette = LocalLuminaColors.current
    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(profilePhotoPath) {
        avatarBitmap = if (profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(profilePhotoPath)
            }
        } else {
            null
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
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
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF5B5CE6)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "EXECUTING",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                ),
                color = palette.inkPrimary
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.violetSoft,
                border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.25f))
            ) {
                Text(
                    text = "Lumina",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.violet,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.cardBg)
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .clickable(onClick = onBellClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Reminders",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(20.dp)
                )
                if (hasPendingReminders) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-7).dp, y = 7.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.violetSoft)
                    .border(1.5.dp, palette.violet.copy(alpha = 0.4f), CircleShape)
                    .clickable(onClick = onAvatarClick),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap!!.asImageBitmap(),
                        contentDescription = "Profile",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = "Profile",
                        tint = palette.violet,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LuminaProgressRing(
    progress: Float,
    percentText: String,
    subtitleText: String,
    deltaText: String? = null,
    modifier: Modifier = Modifier,
    ringSize: Dp = 112.dp,
    strokeWidth: Dp = 12.dp
) {
    val palette = LocalLuminaColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "luminaRing"
    )
    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)

            drawArc(
                color = palette.violetSoft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(palette.indigo, palette.violet, Color(0xFFA78BFA), palette.indigo)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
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
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary
            )
            if (deltaText != null) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = palette.emerald
                )
            }
        }
    }
}

@Composable
fun LuminaBottomNavBar(
    currentTab: LuminaTab,
    onSelectTab: (LuminaTab) -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current

    Surface(
        color = palette.navBg,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LuminaTab.entries.forEach { tab ->
                val selected = currentTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) palette.violetSoft else Color.Transparent)
                        .clickable {
                            haptics.tabSelect()
                            onSelectTab(tab)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) palette.violet else palette.inkSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (selected) palette.violet else palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

data class LuminaHabitVisual(
    val icon: ImageVector,
    val tint: Color,
    val badgeBg: Color
)

@Composable
fun luminaHabitVisual(iconKey: String, colorKey: String): LuminaHabitVisual {
    val palette = LocalLuminaColors.current
    val tint = when (colorKey.lowercase()) {
        "sky", "blue", "cyan" -> Color(0xFF2563EB)
        "rose", "pink", "coral" -> Color(0xFFEC4899)
        "amber", "orange", "gold" -> Color(0xFFF97316)
        "emerald", "mint", "green" -> Color(0xFF10B981)
        "indigo", "violet", "purple" -> Color(0xFF7C3AED)
        else -> when (iconKey.lowercase()) {
            "water" -> Color(0xFF0EA5E9)
            "fitness" -> Color(0xFFEC4899)
            "reading" -> Color(0xFFF97316)
            "laptop", "coding" -> Color(0xFF3B82F6)
            "sleep" -> Color(0xFF6366F1)
            else -> palette.violet
        }
    }
    val badgeBg = if (palette.isDark) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.13f)
    val icon = when (iconKey.lowercase()) {
        "water" -> Icons.Outlined.WaterDrop
        "fitness" -> Icons.Outlined.FitnessCenter
        "reading" -> Icons.Outlined.MenuBook
        "laptop" -> Icons.Outlined.LaptopMac
        "coding" -> Icons.Outlined.Code
        "sleep" -> Icons.Outlined.Bedtime
        "mindfulness" -> Icons.Outlined.SelfImprovement
        "journal" -> Icons.Outlined.Edit
        "fire" -> Icons.Outlined.LocalFireDepartment
        else -> Icons.Outlined.AutoAwesome
    }
    return LuminaHabitVisual(icon = icon, tint = tint, badgeBg = badgeBg)
}

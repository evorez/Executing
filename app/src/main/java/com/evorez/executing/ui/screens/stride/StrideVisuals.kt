package com.evorez.executing.ui.screens.stride

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object StridePalette {
    val CanvasBg = Color(0xFFF4F1FA)
    val CardWhite = Color(0xFFFFFFFF)
    val CardSoftLavender = Color(0xFFF6F3FC)
    val CardBorder = Color(0xFFE7E1F4)
    val HeroTop = Color(0xFF5D42A6)
    val HeroBottom = Color(0xFF432E7C)
    val PurplePrimary = Color(0xFF6B3DF5)
    val PurpleMid = Color(0xFF7D55FA)
    val PurpleSoft = Color(0xFFEDE7FE)
    val PurpleRingTrack = Color(0xFF7E66C2)
    val PurpleRingActive = Color(0xFFC9A6FF)
    val InkPrimary = Color(0xFF19152E)
    val InkSecondary = Color(0xFF635D7C)
    val InkMuted = Color(0xFF948DA9)
    val FlameOrange = Color(0xFFFF8A2B)
    val FlameSoft = Color(0xFFFFF1E4)
    val SuccessGreen = Color(0xFF16A34A)
    val SuccessSoft = Color(0xFFDCFCE7)
    val GoldLaurel = Color(0xFFD99B4E)
}

enum class StrideTab(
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
fun StrideSunriseBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val headerH = minOf(h, 240.dp.toPx())

        drawRect(color = StridePalette.CanvasBg)

        // Pastel sunrise sky wash
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFEAE3F8),
                    Color(0xFFF5ECEB),
                    StridePalette.CanvasBg
                ),
                startY = 0f,
                endY = headerH
            ),
            size = androidx.compose.ui.geometry.Size(w, headerH)
        )

        // Warm sun glow on right horizon
        val sunCenter = Offset(w * 0.78f, headerH * 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF4D9).copy(alpha = 0.95f),
                    Color(0xFFFDE0C8).copy(alpha = 0.50f),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = headerH * 0.55f
            ),
            radius = headerH * 0.55f,
            center = sunCenter
        )

        // Layered lavender mountain silhouettes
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
                colors = listOf(Color(0xFFD6CBEF).copy(alpha = 0.65f), StridePalette.CanvasBg),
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
                colors = listOf(Color(0xFFC5B6E8).copy(alpha = 0.50f), StridePalette.CanvasBg),
                startY = headerH * 0.52f,
                endY = headerH
            )
        )
    }
}

@Composable
fun StrideTopBrandBar(
    hasNotificationAlert: Boolean,
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = statusTop + 8.dp, start = 18.dp, end = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Dual-pill purple Stride emblem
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
                            Brush.verticalGradient(listOf(Color(0xFF9C7AFF), StridePalette.PurplePrimary))
                        )
                )
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(20.dp)
                        .rotate(18f)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.verticalGradient(listOf(StridePalette.PurplePrimary, StridePalette.HeroBottom))
                        )
                )
            }
            Text(
                text = "Stride",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = StridePalette.InkPrimary
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = StridePalette.PurpleSoft
            ) {
                Text(
                    text = "EXECUTING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = StridePalette.PurplePrimary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(2.dp, CircleShape, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
                    .border(1.dp, StridePalette.CardBorder, CircleShape)
                    .clickable(onClick = onNotificationsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = StridePalette.InkPrimary,
                    modifier = Modifier.size(20.dp)
                )
                if (hasNotificationAlert) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-8).dp, y = 8.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(StridePalette.PurplePrimary)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(2.dp, CircleShape, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
                    .border(1.dp, StridePalette.CardBorder, CircleShape)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = StridePalette.InkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun StrideCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        color = StridePalette.CardWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, StridePalette.CardBorder)
    ) {
        content()
    }
}

data class StrideCategoryStyle(
    val icon: ImageVector,
    val bgColor: Color,
    val iconTint: Color
)

fun strideCategoryStyle(iconKey: String, category: String): StrideCategoryStyle {
    val k = "${iconKey.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k -> StrideCategoryStyle(
            Icons.Outlined.WaterDrop,
            Color(0xFFE6F3FF),
            Color(0xFF0EA5E9)
        )
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k -> StrideCategoryStyle(
            Icons.Outlined.FitnessCenter,
            Color(0xFFFFEAEB),
            Color(0xFFEF4444)
        )
        "read" in k || "book" in k || "study" in k -> StrideCategoryStyle(
            Icons.Outlined.AutoStories,
            Color(0xFFE7F8EF),
            Color(0xFF10B981)
        )
        "medit" in k || "mind" in k || "breath" in k -> StrideCategoryStyle(
            Icons.Outlined.SelfImprovement,
            Color(0xFFF1EAFE),
            Color(0xFF8B5CF6)
        )
        "journal" in k || "write" in k || "note" in k -> StrideCategoryStyle(
            Icons.Outlined.EditNote,
            Color(0xFFF1EAFE),
            Color(0xFF7C3AED)
        )
        "sleep" in k || "night" in k || "rest" in k -> StrideCategoryStyle(
            Icons.Outlined.Nightlight,
            Color(0xFFFFF5DC),
            Color(0xFFD97706)
        )
        "code" in k || "dev" in k || "build" in k -> StrideCategoryStyle(
            Icons.Outlined.Code,
            Color(0xFFE8F0FE),
            Color(0xFF3B82F6)
        )
        "work" in k || "deep" in k || "focus" in k -> StrideCategoryStyle(
            Icons.Outlined.WorkOutline,
            Color(0xFFE8F0FE),
            Color(0xFF4F46E5)
        )
        "energy" in k || "habit" in k || "discipline" in k -> StrideCategoryStyle(
            Icons.Outlined.Bolt,
            Color(0xFFEDE7FE),
            Color(0xFF6B3DF5)
        )
        else -> StrideCategoryStyle(
            Icons.Outlined.CheckCircle,
            Color(0xFFEDE7FE),
            Color(0xFF6B3DF5)
        )
    }
}

@Composable
fun StrideCategoryTile(
    iconKey: String,
    category: String,
    size: Dp = 42.dp
) {
    val style = remember(iconKey, category) { strideCategoryStyle(iconKey, category) }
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
fun StrideHeroRing(
    progress: Float,
    centerLabel: String,
    subLabel: String,
    size: Dp = 96.dp
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = StridePalette.PurpleRingTrack.copy(alpha = 0.55f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color(0xFFD5B7FF),
                        Color(0xFF9F7AEA),
                        Color(0xFFD5B7FF)
                    )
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
fun StrideLaurelCrestBadge(days: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(54.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val wreathRadius = size.minDimension * 0.43f

            // Gold laurel leaves on left & right
            for (side in listOf(-1f, 1f)) {
                for (i in 0..4) {
                    val angleDeg = 125f + i * 24f
                    val rad = (angleDeg * PI / 180.0).toFloat()
                    val lx = cx + side * cos(rad) * wreathRadius * -0.95f
                    val ly = cy + sin(rad) * wreathRadius * 0.88f
                    drawCircle(
                        color = StridePalette.GoldLaurel,
                        radius = 2.6.dp.toPx(),
                        center = Offset(lx, ly)
                    )
                }
            }

            // Purple hexagonal badge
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
                brush = Brush.verticalGradient(listOf(StridePalette.PurpleMid, StridePalette.HeroBottom))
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
fun StrideBottomNavBar(
    selectedTab: StrideTab,
    onSelectTab: (StrideTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFFFDFCFF),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, StridePalette.CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StrideTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) StridePalette.PurpleSoft else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (selected) StridePalette.PurplePrimary else StridePalette.InkSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) StridePalette.PurplePrimary else StridePalette.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

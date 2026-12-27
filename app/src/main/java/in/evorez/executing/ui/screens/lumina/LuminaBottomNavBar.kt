package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.theme.ExecutingTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar
import `in`.evorez.executing.ui.navigation.ExecutingNavbarIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun LuminaBottomNavBar(
    currentTab: LuminaTab,
    onSelectTab: (LuminaTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    showFocusTab: Boolean = true
) {
    val palette = LocalLuminaColors.current
    val tabs = remember(showFocusTab) {
        if (showFocusTab) LuminaTab.entries.toList()
        else LuminaTab.entries.filter { it != LuminaTab.FOCUS }
    }
    val items = remember(tabs) {
        tabs.map { EditionNavItem(it.label, it.icon, it.icon) }
    }
    val lensFillBrush = remember(palette.isDark, useExternalGlassSurface) {
        if (useExternalGlassSurface) {
            Brush.verticalGradient(
                if (!palette.isDark) {
                    listOf(palette.violet.copy(alpha = 0.18f), palette.indigo.copy(alpha = 0.10f))
                } else {
                    listOf(palette.violet.copy(alpha = 0.34f), palette.indigo.copy(alpha = 0.18f))
                }
            )
        } else {
            Brush.verticalGradient(
                listOf(palette.violetSoft, palette.violetSoft.copy(alpha = 0.72f))
            )
        }
    }
    val lensBorderBrush = remember(palette.isDark) {
        Brush.linearGradient(
            if (!palette.isDark) {
                listOf(Color.White.copy(alpha = 0.88f), palette.violet.copy(alpha = 0.28f))
            } else {
                listOf(Color.White.copy(alpha = 0.32f), palette.violet.copy(alpha = 0.38f))
            }
        )
    }

    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0),
        onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
        containerColor = if (useExternalGlassSurface) Color.Transparent else palette.navBg,
        containerBorderColor = if (useExternalGlassSurface) Color.Transparent else palette.cardBorder,
        lensFillBrush = lensFillBrush,
        lensBorderBrush = lensBorderBrush,
        activeContentColor = palette.violet,
        inactiveContentColor = palette.inkSecondary,
        containerCornerRadius = 999.dp,
        lensCornerRadius = 999.dp,
        horizontalMargin = 18.dp,
        verticalMargin = 10.dp,
        navHeight = 64.dp,
        shadowElevation = if (useExternalGlassSurface) 0.dp else 10.dp,
        iconSize = 22.dp,
        labelFontSize = 11.5.sp,
        hostedInExternalPill = useExternalGlassSurface,
        onInteractionChanged = onInteractionChanged
    )
}

data class LuminaHabitVisual(
    val icon: ImageVector,
    val tint: Color,
    val badgeBg: Color
)

@Composable
fun luminaHabitVisual(iconKey: String, colorKey: String, habitName: String = ""): LuminaHabitVisual {
    val palette = LocalLuminaColors.current
    val k = "${iconKey.lowercase()} ${habitName.lowercase()}"
    val tint = when (colorKey.lowercase()) {
        "sky", "blue", "cyan" -> Color(0xFF2563EB)
        "rose", "pink", "coral" -> Color(0xFFEC4899)
        "amber", "orange", "gold" -> Color(0xFFF97316)
        "emerald", "mint", "green" -> Color(0xFF10B981)
        "indigo", "violet", "purple" -> Color(0xFF7C3AED)
        else -> when {
            "water" in k || "hydrat" in k || "drink" in k -> Color(0xFF0EA5E9)
            "fitness" in k || "workout" in k || "train" in k || "gym" in k -> Color(0xFFEC4899)
            "read" in k || "book" in k || "study" in k -> Color(0xFFF97316)
            "laptop" in k || "code" in k || "coding" in k -> Color(0xFF3B82F6)
            "sleep" in k || "moon" in k -> Color(0xFF6366F1)
            else -> palette.violet
        }
    }
    val badgeBg = if (palette.isDark) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.13f)
    val icon = when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "fitness" in k || "workout" in k || "train" in k || "gym" in k -> Icons.Outlined.FitnessCenter
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.MenuBook
        "laptop" in k -> Icons.Outlined.LaptopMac
        "code" in k || "coding" in k -> Icons.Outlined.Code
        "sleep" in k || "moon" in k -> Icons.Outlined.Bedtime
        "mind" in k || "medit" in k || "health" in k -> Icons.Outlined.SelfImprovement
        "journal" in k || "edit" in k || "write" in k -> Icons.Outlined.Edit
        "fire" in k || "focus" in k || "bolt" in k -> Icons.Outlined.LocalFireDepartment
        else -> Icons.Outlined.AutoAwesome
    }
    return LuminaHabitVisual(icon = icon, tint = tint, badgeBg = badgeBg)
}

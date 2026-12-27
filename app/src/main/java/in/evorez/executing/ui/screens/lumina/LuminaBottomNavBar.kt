package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar

@Composable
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

package com.evorez.executing.ui.screens.aura

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.domain.engine.DisciplineRankingState
import com.evorez.executing.domain.engine.RewardsEngineSnapshot
import com.evorez.executing.ui.components.HomeRankHeaderBadge
import com.evorez.executing.ui.navigation.EditionNavItem
import com.evorez.executing.ui.navigation.EditionSlidingNavBar
import com.evorez.executing.ui.navigation.ExecutingNavbarIcons

@Immutable
data class AuraPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val cardBg: Color,
    val cardSoftBg: Color,
    val cardBorder: Color,
    val navBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val accentMid: Color,
    val mintBg: Color,
    val mintInk: Color,
    val peachBg: Color,
    val peachInk: Color,
    val skyBg: Color,
    val skyInk: Color,
    val danger: Color,
    val chipInactiveBg: Color,
    val shadowColor: Color
)

fun buildAuraPalette(
    isDark: Boolean,
    accentOverride: Color? = null
): AuraPalette {
    val accent = accentOverride ?: if (isDark) Color(0xFF8C7EF8) else Color(0xFF7364F0)
    val accentDeep = if (accentOverride != null) {
        lerp(accentOverride, Color.Black, if (isDark) 0.16f else 0.20f)
    } else if (isDark) {
        Color(0xFF7060ED)
    } else {
        Color(0xFF5D4DE0)
    }
    val accentMid = if (accentOverride != null) {
        lerp(accentOverride, Color.White, if (isDark) 0.24f else 0.26f)
    } else if (isDark) {
        Color(0xFFA79CFA)
    } else {
        Color(0xFF9487F6)
    }
    return if (!isDark) {
        val soft = if (accentOverride != null) lerp(Color.White, accentOverride, 0.14f) else Color(0xFFEBE7FE)
        AuraPalette(
            isDark = false,
            bgTop = Color(0xFFF9F8FD),
            bgBottom = Color(0xFFF2EFFA),
            wavePrimary = Color(0xFFE7E1FB),
            waveSecondary = Color(0xFFEDE8FC),
            cardBg = Color(0xFFFFFFFF),
            cardSoftBg = Color(0xFFF6F4FC),
            cardBorder = Color(0xFFE8E3F6),
            navBg = Color(0xEBFFFFFF),
            inkPrimary = Color(0xFF171625),
            inkSecondary = Color(0xFF6A687E),
            inkMuted = Color(0xFF9A97B0),
            accent = accent,
            accentDeep = accentDeep,
            accentSoft = soft,
            accentMid = accentMid,
            mintBg = Color(0xFFDCF7EA),
            mintInk = Color(0xFF0E8F63),
            peachBg = Color(0xFFFBF0E6),
            peachInk = Color(0xFFD97706),
            skyBg = Color(0xFFE8F1FD),
            skyInk = Color(0xFF3B82F6),
            danger = Color(0xFFEF4444),
            chipInactiveBg = Color(0xFFF0EDF8),
            shadowColor = Color(0x16534599)
        )
    } else {
        val soft = if (accentOverride != null) lerp(Color(0xFF171528), accentOverride, 0.28f) else Color(0xFF2B2552)
        AuraPalette(
            isDark = true,
            bgTop = Color(0xFF0B0A14),
            bgBottom = Color(0xFF121022),
            wavePrimary = Color(0xFF211C3D),
            waveSecondary = Color(0xFF191530),
            cardBg = Color(0xFF171528),
            cardSoftBg = Color(0xFF1E1B34),
            cardBorder = Color(0xFF2E294D),
            navBg = Color(0xDC151324),
            inkPrimary = Color(0xFFF4F2FF),
            inkSecondary = Color(0xFFBBB5DA),
            inkMuted = Color(0xFF817BA5),
            accent = accent,
            accentDeep = accentDeep,
            accentSoft = soft,
            accentMid = accentMid,
            mintBg = Color(0xFF12362B),
            mintInk = Color(0xFF34D399),
            peachBg = Color(0xFF352418),
            peachInk = Color(0xFFFBBF24),
            skyBg = Color(0xFF172742),
            skyInk = Color(0xFF60A5FA),
            danger = Color(0xFFFB7185),
            chipInactiveBg = Color(0xFF211D38),
            shadowColor = Color(0x66000000)
        )
    }
}

val LocalAuraColors = compositionLocalOf { buildAuraPalette(false) }

enum class AuraTab(val label: String, val icon: ImageVector) {
    TODAY("Today", ExecutingNavbarIcons.Home),
    HABITS("Habits", ExecutingNavbarIcons.Habits),
    PLANNER("Planner", ExecutingNavbarIcons.Planner),
    INSIGHTS("Insights", ExecutingNavbarIcons.Insights)
}

@Composable
fun AuraWaveBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalAuraColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft diagonal flowing translucent lavender ribbon (top-right sweep)
            val upperWave = Path().apply {
                moveTo(0f, h * 0.14f)
                cubicTo(w * 0.34f, h * 0.24f, w * 0.62f, h * 0.04f, w, h * 0.17f)
                lineTo(w, h * 0.44f)
                cubicTo(w * 0.66f, h * 0.31f, w * 0.34f, h * 0.51f, 0f, h * 0.39f)
                close()
            }
            drawPath(
                path = upperWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.waveSecondary.copy(alpha = if (palette.isDark) 0.35f else 0.55f),
                        palette.wavePrimary.copy(alpha = if (palette.isDark) 0.48f else 0.72f)
                    ),
                    start = Offset(0f, h * 0.12f),
                    end = Offset(w, h * 0.44f)
                )
            )

            // Secondary gentle lower-left swoop
            val lowerWave = Path().apply {
                moveTo(0f, h * 0.60f)
                cubicTo(w * 0.38f, h * 0.48f, w * 0.68f, h * 0.76f, w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = lowerWave,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.waveSecondary.copy(alpha = if (palette.isDark) 0.26f else 0.42f),
                        Color.Transparent
                    ),
                    startY = h * 0.56f,
                    endY = h
                )
            )
        }
        content()
    }
}

@Composable
fun AuraCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    softFill: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAuraColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (palette.isDark) 8.dp else 6.dp,
                shape = shape,
                ambientColor = palette.shadowColor,
                spotColor = palette.shadowColor
            )
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = if (softFill) palette.cardSoftBg else palette.cardBg,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Column(content = content)
    }
}

@Composable
fun AuraTopBrandBar(
    showAvatar: Boolean,
    userInitials: String,
    onSearchClick: () -> Unit,
    onAvatarOrProfileClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    showRankBadge: Boolean = false,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
        // Left: /// EXECUTING by EVOREZ LABS
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Canvas(modifier = Modifier.size(width = 22.dp, height = 22.dp)) {
                val stroke = 2.6.dp.toPx()
                val brush = Brush.linearGradient(
                    colors = listOf(palette.accentMid, palette.accentDeep),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                for (i in 0 until 3) {
                    val xOff = i * 5.8.dp.toPx()
                    drawLine(
                        brush = brush,
                        start = Offset(xOff + 5.5.dp.toPx(), 2.dp.toPx()),
                        end = Offset(xOff + 1.5.dp.toPx(), size.height - 2.dp.toPx()),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "EXECUTING",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "by EVOREZ LABS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 8.sp,
                        letterSpacing = 1.1.sp
                    ),
                    color = palette.inkMuted
                )
            }
        }

        // Right: Search + Avatar (on Today) or Menu (on other tabs)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box {
                if (showAvatar) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.accentMid, palette.accentDeep)
                                )
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (userInitials.isNotBlank()) {
                            Text(
                                text = userInitials.take(2),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = "Account",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More options",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = palette.cardBg
                ) {
                    DropdownMenuItem(
                        text = { Text("Focus Timer", color = palette.inkPrimary) },
                        onClick = { menuExpanded = false; onOpenFocus() }
                    )
                    DropdownMenuItem(
                        text = { Text("Goals", color = palette.inkPrimary) },
                        onClick = { menuExpanded = false; onOpenGoals() }
                    )
                    DropdownMenuItem(
                        text = { Text("Routines", color = palette.inkPrimary) },
                        onClick = { menuExpanded = false; onOpenRoutines() }
                    )
                    DropdownMenuItem(
                        text = { Text("Appearance Studio", color = palette.inkPrimary) },
                        onClick = { menuExpanded = false; onOpenAppearanceStudio() }
                    )
                    DropdownMenuItem(
                        text = { Text("Backup & Restore", color = palette.inkPrimary) },
                        onClick = { menuExpanded = false; onOpenBackup() }
                    )
                    DropdownMenuItem(
                        text = { Text("Ranks & Rewards", color = palette.inkPrimary) },
                        onClick = { menuExpanded = false; onOpenRanksAndRewards() }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings", color = palette.inkPrimary) },
                        onClick = { menuExpanded = false; onOpenSettings() }
                    )
                }
            }
        }
        }

        if (showRankBadge) {
            HomeRankHeaderBadge(
                rankingState = rankingState,
                rewardsSnapshot = rewardsSnapshot,
                isDark = palette.isDark,
                onClick = onOpenRanksAndRewards,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
fun AuraGradientFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAuraColors.current
    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = palette.accent.copy(alpha = 0.45f),
                spotColor = palette.accent.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.accentMid, palette.accentDeep),
                    start = Offset(0f, 0f),
                    end = Offset(140f, 140f)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = "Create",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun AuraBottomNavBar(
    currentTab: AuraTab,
    onSelectTab: (AuraTab) -> Unit,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val tabs = AuraTab.entries
    val items = remember(tabs) {
        tabs.map { EditionNavItem(it.label, it.icon, it.icon) }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0),
        onSelectIndex = { idx -> tabs.getOrNull(idx)?.let(onSelectTab) },
        containerColor = if (useExternalGlassSurface) Color.Transparent else palette.navBg,
        containerBorderColor = if (useExternalGlassSurface) Color.Transparent else palette.cardBorder,
        lensFillBrush = Brush.verticalGradient(
            if (!palette.isDark) {
                listOf(Color.White.copy(alpha = 0.72f), palette.accent.copy(alpha = 0.14f))
            } else {
                listOf(Color.White.copy(alpha = 0.14f), palette.accent.copy(alpha = 0.24f))
            }
        ),
        lensBorderBrush = Brush.verticalGradient(
            if (!palette.isDark) {
                listOf(Color.White.copy(alpha = 0.90f), palette.accent.copy(alpha = 0.34f))
            } else {
                listOf(Color.White.copy(alpha = 0.30f), palette.accent.copy(alpha = 0.44f))
            }
        ),
        activeContentColor = palette.accent,
        inactiveContentColor = if (palette.isDark) palette.inkSecondary else Color(0xFF2D323C),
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

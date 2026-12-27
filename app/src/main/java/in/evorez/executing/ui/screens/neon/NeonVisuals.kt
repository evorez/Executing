package `in`.evorez.executing.ui.screens.neon

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingHeaderAvatarButton
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar
import `in`.evorez.executing.ui.navigation.ExecutingNavbarIcons
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Immutable
data class NeonColors(
    val isDark: Boolean,
    val canvasBg: Color,
    val surfaceMidnight: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val cyan: Color,
    val electricCyan: Color,
    val violet: Color,
    val magenta: Color,
    val lime: Color,
    val amber: Color,
    val danger: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val flameOrange: Color,
    val navBg: Color
)

fun neonColorsFor(
    isDark: Boolean,
    accentOverride: Color? = null
): NeonColors {
    val primaryCyan = accentOverride ?: if (isDark) Color(0xFF00F0FF) else Color(0xFF00A6C4)
    val secondaryCyan = if (accentOverride != null) {
        lerp(primaryCyan, Color.White, if (isDark) 0.16f else 0.08f)
    } else if (isDark) {
        Color(0xFF00E5FF)
    } else {
        Color(0xFF0284C7)
    }
    return if (isDark) {
        NeonColors(
            isDark = true,
            canvasBg = Color(0xFF000000),
            surfaceMidnight = Color(0xFF04060D),
            cardBg = Color(0xFF0B0F1D).copy(alpha = 0.94f),
            cardSoft = Color(0xFF11172B),
            cardBorder = Color(0xFF25325C),
            cyan = primaryCyan,
            electricCyan = secondaryCyan,
            violet = Color(0xFF8B35FF),
            magenta = Color(0xFFFF00B8),
            lime = Color(0xFFB5FF00),
            amber = Color(0xFFFFB800),
            danger = Color(0xFFFF3B6B),
            inkPrimary = Color(0xFFF6F9FF),
            inkSecondary = Color(0xFFA2B4D8),
            inkMuted = Color(0xFF66779E),
            flameOrange = Color(0xFFFF8A2A),
            navBg = Color(0xFF050710)
        )
    } else {
        NeonColors(
            isDark = false,
            canvasBg = Color(0xFFF1F5FF),
            surfaceMidnight = Color(0xFFE6EEFC),
            cardBg = Color.White.copy(alpha = 0.96f),
            cardSoft = Color(0xFFE5ECFA),
            cardBorder = Color(0xFFC5D5F2),
            cyan = primaryCyan,
            electricCyan = secondaryCyan,
            violet = Color(0xFF6D28D9),
            magenta = Color(0xFFC8008F),
            lime = Color(0xFF4D9E00),
            amber = Color(0xFFD97706),
            danger = Color(0xFFE11D48),
            inkPrimary = Color(0xFF0A1228),
            inkSecondary = Color(0xFF435375),
            inkMuted = Color(0xFF7182A6),
            flameOrange = Color(0xFFEA580C),
            navBg = Color.White
        )
    }
}

val LocalNeonColors = compositionLocalOf { neonColorsFor(isDark = true) }

enum class NeonTab(val label: String) {
    HOME("Home"),
    HABITS("Habits"),
    PLAN("Plan"),
    STATUS("Status"),
    PROFILE("Profile")
}

@Composable
fun NeonBackdropCanvas(modifier: Modifier = Modifier) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.canvasBg)
        if (resolved.liteMode || !resolved.illustrationsEnabled) return@Canvas

        // Deep midnight atmospheric gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.surfaceMidnight,
                    palette.canvasBg,
                    palette.surfaceMidnight.copy(alpha = 0.85f)
                )
            )
        )

        val beamAlpha = if (palette.isDark) 0.16f else 0.08f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.magenta.copy(alpha = beamAlpha * 0.85f), palette.magenta.copy(alpha = 0f)),
                center = Offset(size.width * 0.86f, size.height * 0.10f),
                radius = size.width * 0.78f
            ),
            radius = size.width * 0.78f,
            center = Offset(size.width * 0.86f, size.height * 0.10f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.cyan.copy(alpha = beamAlpha * 0.80f), palette.cyan.copy(alpha = 0f)),
                center = Offset(size.width * 0.14f, size.height * 0.28f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.14f, size.height * 0.28f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.violet.copy(alpha = beamAlpha * 0.75f), palette.violet.copy(alpha = 0f)),
                center = Offset(size.width * 0.65f, size.height * 0.78f),
                radius = size.width * 0.80f
            ),
            radius = size.width * 0.80f,
            center = Offset(size.width * 0.65f, size.height * 0.78f)
        )
    }
}

@Composable
fun NeonTopBrandBar(
    isDark: Boolean,
    profilePhotoPath: String = "",
    userName: String = "",
    onToggleTheme: () -> Unit,
    onLongPressThemeToggle: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    showRankBadge: Boolean = false,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {}
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    ExecutingHeaderBarRow(
        modifier = modifier.executingTopSafePadding(),
        horizontalPadding = 16.dp,
        verticalPadding = 8.dp,
        leftContent = { maxLeftWidth ->
            ExecutingTopLeftBrand(
                editionSuffix = null,
                textColor = palette.inkPrimary,
                iconSize = 36.dp,
                fontSize = 17.5.sp,
                letterSpacing = 0.75.sp,
                fontWeight = FontWeight.ExtraBold,
                stackEditionPillBelow = false,
                maxWidth = maxLeftWidth
            )
        },
        centerBadge = if (showRankBadge) {
            {
                HomeRankHeaderBadge(
                    rankingState = rankingState,
                    rewardsSnapshot = rewardsSnapshot,
                    isDark = palette.isDark,
                    onClick = onOpenRanksAndRewards,
                    fillWidth = false
                )
            }
        } else null,
        rightContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NeonCircleIconButton(
                    icon = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = stringResource(R.string.a11y_toggle_dark_or_light_mode_long_press_to_open_appearance),
                    onClick = onToggleTheme,
                    onLongClick = {
                        haptics.segmentSwitch()
                        onLongPressThemeToggle()
                    }
                )
                Box {
                    NeonCircleIconButton(
                        icon = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.a11y_notifications),
                        onClick = onOpenNotifications
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.lime)
                            .align(Alignment.TopEnd)
                    )
                }
                ExecutingHeaderAvatarButton(
                    profilePhotoPath = profilePhotoPath,
                    userName = userName,
                    size = 35.dp,
                    containerColor = if (resolved.liteMode) palette.cardSoft else palette.cardSoft.copy(alpha = 0.85f),
                    borderColor = palette.cyan.copy(alpha = 0.55f),
                    borderWidth = 1.dp,
                    tint = palette.cyan,
                    contentDescription = stringResource(R.string.a11y_profile_settings),
                    onClick = {
                        haptics.buttonPress()
                        onOpenSettings()
                    }
                )
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NeonCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 35.dp
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val interactionSource = remember { MutableInteractionSource() }
    val rippleIndication = ripple(bounded = true, radius = size / 2)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (resolved.liteMode) palette.cardSoft.copy(alpha = 1f) else palette.cardSoft.copy(alpha = 0.85f))
            .border(1.dp, palette.cardBorder, CircleShape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = rippleIndication,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = rippleIndication,
                        onClick = onClick
                    )
                }
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.inkPrimary,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderBrush: Brush? = null,
    chamfered: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val shape: androidx.compose.ui.graphics.Shape = if (chamfered) {
        CyberChamferShape(cutDp = 12.dp)
    } else {
        RoundedCornerShape(cornerRadius)
    }
    val glassActive = !resolved.liteMode && resolved.glassEnabled
    val alphaScale = if (glassActive) resolved.effectiveTransparency.coerceIn(0.50f, 0.96f) else 1f
    val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
    val sheenStrength = if (glassActive && !palette.isDark) (0.55f + 0.45f * blurNorm) * resolved.effectiveGlassIntensity else 0f

    val fillBrush = remember(palette.isDark, palette.cardBg, palette.cardSoft, alphaScale, glassActive) {
        if (!glassActive) {
            SolidColor(palette.cardBg.copy(alpha = 1f))
        } else if (palette.isDark) {
            SolidColor(palette.cardBg.copy(alpha = alphaScale))
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (0.94f * alphaScale).coerceIn(0.58f, 0.98f)),
                    palette.cardBg.copy(alpha = (0.86f * alphaScale).coerceIn(0.52f, 0.95f)),
                    palette.cardSoft.copy(alpha = (0.78f * alphaScale).coerceIn(0.48f, 0.92f))
                )
            )
        }
    }

    val effectiveBorder = when {
        !glassActive -> BorderStroke(1.dp, palette.cardBorder)
        borderBrush != null -> BorderStroke(1.15.dp, borderBrush)
        else -> BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    palette.cyan.copy(alpha = if (palette.isDark) 0.42f else 0.48f),
                    palette.cardBorder.copy(alpha = 0.85f),
                    palette.magenta.copy(alpha = if (palette.isDark) 0.34f else 0.36f)
                )
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!chamfered && resolved.shadowsEnabled) {
                    Modifier.outwardGlassShadow(
                        cornerRadius = cornerRadius,
                        elevation = if (palette.isDark) 5.dp else 7.dp,
                        shadowColor = if (palette.isDark) palette.cyan.copy(alpha = 0.10f) else Color(0xFF0A1228).copy(alpha = 0.08f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(fillBrush)
            .then(
                if (sheenStrength > 0.01f && !chamfered) {
                    Modifier.drawBehind {
                        val rPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (if (palette.isDark) 0.10f else 0.36f) * sheenStrength),
                                    Color.White.copy(alpha = 0f)
                                ),
                                startY = 0f,
                                endY = size.height * 0.46f
                            ),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                } else Modifier
            )
            .border(effectiveBorder, shape)
            .then(
                when {
                    onClick != null && onLongClick != null ->
                        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    onClick != null ->
                        Modifier.clickable(onClick = onClick)
                    onLongClick != null ->
                        Modifier.combinedClickable(onClick = {}, onLongClick = onLongClick)
                    else -> Modifier
                }
            )
    ) {
        content()
    }
}

@Composable
fun NeonSectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title.uppercase(),
                fontFamily = ExecutingFonts.ManropeFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 0.8.sp,
                color = palette.inkPrimary
            )
            Text(
                text = "///",
                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = palette.magenta
            )
        }
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = palette.cyan
            )
        }
    }
}

@Composable
fun NeonChamferButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    brush: Brush? = null,
    borderColor: Color? = null,
    contentColor: Color = Color(0xFF050814)
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val shape = CyberChamferShape(cutDp = 11.dp, topLeftCut = true, topRightCut = false, bottomRightCut = true, bottomLeftCut = false)
    val fillBrush = brush ?: Brush.horizontalGradient(
        listOf(palette.lime, palette.cyan, palette.magenta)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fillBrush)
            .border(
                width = 1.2.dp,
                color = borderColor ?: (if (resolved.liteMode) palette.cardBorder else Color.White.copy(alpha = 0.35f)),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                fontFamily = ExecutingFonts.ManropeFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                letterSpacing = 1.1.sp,
                color = contentColor
            )
            if (!trailingText.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = trailingText,
                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
fun NeonProgressRing(
    percent: Int,
    subtitle: String = "DAILY COMPLETE",
    size: Dp = 118.dp,
    strokeDp: Dp = 11.dp,
    hasData: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val policy = ExecutingTheme.motionPolicy
    val targetRatio = if (hasData) (percent.coerceIn(0, 100)) / 100f else 0f
    val ratio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.contentSpec(policy),
        label = "neon_ring_progress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeDp.toPx()
            val pad = stroke / 2f + 3.dp.toPx()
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
                if (!resolved.liteMode && resolved.glowEnabled) {
                    drawArc(
                        color = palette.cyan.copy(alpha = 0.22f),
                        startAngle = -90f,
                        sweepAngle = 360f * ratio,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke * 1.65f, cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(palette.cyan, palette.electricCyan, palette.violet, palette.magenta, palette.cyan)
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
                text = if (hasData) "$percent%" else "—",
                fontFamily = ExecutingFonts.ManropeFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (hasData) {
                    if (size < 84.dp) 15.sp else 24.sp
                } else 16.sp,
                color = if (hasData) palette.inkPrimary else palette.inkSecondary,
                maxLines = 1
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (size < 84.dp) 8.sp else 9.sp,
                    letterSpacing = 0.6.sp,
                    color = palette.cyan,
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
    onInteractionChanged: (Boolean) -> Unit = {},
    showFocusTab: Boolean = false,
    isFocusSelected: Boolean = false,
    onSelectFocus: () -> Unit = {}
) {
    val palette = LocalNeonColors.current
    val tabs = NeonTab.entries
    val items = remember(showFocusTab) {
        if (!showFocusTab) {
            tabs.map { tab ->
                when (tab) {
                    NeonTab.HOME -> EditionNavItem(tab.label, ExecutingNavbarIcons.Home, ExecutingNavbarIcons.Home)
                    NeonTab.HABITS -> EditionNavItem(tab.label, ExecutingNavbarIcons.Habits, ExecutingNavbarIcons.Habits)
                    NeonTab.PLAN -> EditionNavItem(tab.label, ExecutingNavbarIcons.Planner, ExecutingNavbarIcons.Planner)
                    NeonTab.STATUS -> EditionNavItem(tab.label, ExecutingNavbarIcons.Insights, ExecutingNavbarIcons.Insights)
                    NeonTab.PROFILE -> EditionNavItem(tab.label, Icons.Outlined.Person, Icons.Outlined.Person)
                }
            }
        } else {
            listOf(
                EditionNavItem(NeonTab.HOME.label, ExecutingNavbarIcons.Home, ExecutingNavbarIcons.Home),
                EditionNavItem(NeonTab.HABITS.label, ExecutingNavbarIcons.Habits, ExecutingNavbarIcons.Habits),
                EditionNavItem("Focus", ExecutingNavbarIcons.Focus, ExecutingNavbarIcons.Focus),
                EditionNavItem(NeonTab.PLAN.label, ExecutingNavbarIcons.Planner, ExecutingNavbarIcons.Planner),
                EditionNavItem(NeonTab.STATUS.label, ExecutingNavbarIcons.Insights, ExecutingNavbarIcons.Insights)
            )
        }
    }
    val selectedIndex = if (!showFocusTab) {
        tabs.indexOf(selectedTab).coerceAtLeast(0)
    } else if (isFocusSelected) {
        2
    } else {
        when (selectedTab) {
            NeonTab.HOME -> 0
            NeonTab.HABITS -> 1
            NeonTab.PLAN -> 3
            NeonTab.STATUS -> 4
            NeonTab.PROFILE -> 0
        }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelectIndex = { idx ->
            if (!showFocusTab) {
                onSelectTab(tabs[idx])
            } else {
                when (idx) {
                    0 -> onSelectTab(NeonTab.HOME)
                    1 -> onSelectTab(NeonTab.HABITS)
                    2 -> onSelectFocus()
                    3 -> onSelectTab(NeonTab.PLAN)
                    4 -> onSelectTab(NeonTab.STATUS)
                }
            }
        },
        containerColor = palette.navBg,
        containerBorderColor = palette.cardBorder,
        lensFillBrush = Brush.linearGradient(
            listOf(
                palette.magenta.copy(alpha = 0.34f),
                palette.cyan.copy(alpha = 0.30f)
            )
        ),
        lensBorderBrush = SolidColor(palette.cyan.copy(alpha = 0.72f)),
        activeContentColor = if (palette.isDark) palette.cyan else palette.violet,
        inactiveContentColor = palette.inkMuted,
        containerCornerRadius = 999.dp,
        lensCornerRadius = 999.dp,
        horizontalMargin = 18.dp,
        verticalMargin = 10.dp,
        navHeight = 64.dp,
        shadowElevation = if (palette.isDark) 14.dp else 6.dp,
        iconSize = 22.dp,
        labelFontSize = 11.5.sp,
        hostedInExternalPill = hostedInExternalPill,
        onInteractionChanged = onInteractionChanged,
        modifier = modifier
    )
}

fun neonIconForKey(key: String, category: String = "", habitName: String = ""): ImageVector {
    val k = "${key.lowercase()} ${habitName.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "fitness" in k || "workout" in k || "train" in k || "gym" in k -> Icons.Outlined.FitnessCenter
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "mind" in k || "medit" in k || "health" in k -> Icons.Outlined.SelfImprovement
        "sleep" in k || "moon" in k -> Icons.Outlined.Bedtime
        "laptop" in k -> Icons.Outlined.LaptopMac
        "code" in k || "coding" in k -> Icons.Outlined.Code
        "journal" in k || "edit" in k || "write" in k -> Icons.Outlined.EditNote
        "work" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Bolt
    }
}

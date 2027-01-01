package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.theme.ExecutingTheme
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.navigation.EditionSlidingNavBar
import `in`.evorez.executing.ui.navigation.ExecutingNavbarIcons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.ui.components.ExecutingHeaderAvatarButton
import `in`.evorez.executing.ui.components.ExecutingHeaderBarRow
import `in`.evorez.executing.ui.components.ExecutingTopLeftBrand
import `in`.evorez.executing.ui.components.HomeRankHeaderBadge
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.theme.resolveAccentOnColor

@Immutable
data class VertexColors(
    val isDark: Boolean,
    val canvasBg: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val flameOrange: Color,
    val flameSoft: Color,
    val navBg: Color
)

fun vertexColorsFor(
    isDark: Boolean,
    glassIntensity: Float = 0.85f,
    accentOverride: Color? = null
): VertexColors {
    val rawAccent = accentOverride ?: if (isDark) Color(0xFF7CFF1B) else Color(0xFF16A34A)
    val onAccent = if (accentOverride != null) resolveAccentOnColor(rawAccent) else if (isDark) Color(0xFF061204) else Color.White
    val cardAlpha = (0.72f + glassIntensity.coerceIn(0f, 1f) * 0.24f)

    return if (isDark) {
        val softBg = lerp(Color(0xFF0A100A), rawAccent, 0.14f)
        val borderTint = lerp(Color(0xFF1E291E), rawAccent, 0.24f)
        VertexColors(
            isDark = true,
            canvasBg = Color(0xFF000000),
            cardBg = Color(0xFF0B100B).copy(alpha = cardAlpha),
            cardSoft = Color(0xFF111811),
            cardBorder = borderTint,
            accent = rawAccent,
            accentDeep = lerp(Color(0xFF1A2B14), rawAccent, 0.55f),
            accentSoft = softBg,
            onAccent = onAccent,
            inkPrimary = Color(0xFFF3F8F1),
            inkSecondary = Color(0xFFA9B9A6),
            inkMuted = Color(0xFF6B7B69),
            flameOrange = Color(0xFFFF9F43),
            flameSoft = Color(0xFF281C11),
            navBg = Color(0xFF070A07)
        )
    } else {
        VertexColors(
            isDark = false,
            canvasBg = Color(0xFFF3F7F2),
            cardBg = Color(0xFFFFFFFF).copy(alpha = cardAlpha.coerceAtLeast(0.88f)),
            cardSoft = Color(0xFFEAF1E8),
            cardBorder = lerp(Color(0xFFD5E1D2), rawAccent, 0.25f),
            accent = rawAccent,
            accentDeep = lerp(rawAccent, Color.Black, 0.22f),
            accentSoft = lerp(Color(0xFFFFFFFF), rawAccent, 0.16f),
            onAccent = onAccent,
            inkPrimary = Color(0xFF0E180D),
            inkSecondary = Color(0xFF475845),
            inkMuted = Color(0xFF7E8E7C),
            flameOrange = Color(0xFFEA580C),
            flameSoft = Color(0xFFFFEDD5),
            navBg = Color(0xFFFAFCF9)
        )
    }
}

val LocalVertexColors = compositionLocalOf { vertexColorsFor(isDark = true) }

enum class VertexTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", ExecutingNavbarIcons.Home, ExecutingNavbarIcons.Home),
    CALENDAR("Tasks", ExecutingNavbarIcons.Habits, ExecutingNavbarIcons.Habits),
    STATS("Insights", ExecutingNavbarIcons.Insights, ExecutingNavbarIcons.Insights),
    SETTINGS("Settings", Icons.Outlined.Settings, Icons.Outlined.Settings)
}

@Composable
fun VertexBackdropCanvas(modifier: Modifier = Modifier) {
    val palette = LocalVertexColors.current
    val resolved = ExecutingTheme.resolved
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(color = palette.canvasBg)
        if (resolved.liteMode || !resolved.illustrationsEnabled) return@Canvas

        val glowAlphaTop = if (palette.isDark) 0.20f else 0.14f
        val glowAlphaEdge = if (palette.isDark) 0.14f else 0.08f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.accent.copy(alpha = glowAlphaTop), palette.accent.copy(alpha = 0f)),
                center = Offset(w * 0.5f, h * 0.06f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.5f, h * 0.06f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.accent.copy(alpha = glowAlphaEdge), palette.accent.copy(alpha = 0f)),
                center = Offset(w * 0.05f, h * 0.62f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.05f, h * 0.62f)
        )
    }
}

@Composable
fun VertexMountainHeroArt(
    modifier: Modifier = Modifier,
    accentOverride: Color? = null
) {
    val palette = LocalVertexColors.current
    val glow = accentOverride ?: palette.accent
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A1409),
                    lerp(Color(0xFF0D1D0A), glow, 0.28f),
                    Color(0xFF070C07)
                )
            )
        )

        // Atmospheric mist behind peaks
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.42f), glow.copy(alpha = 0f)),
                center = Offset(w * 0.65f, h * 0.30f),
                radius = h * 0.85f
            ),
            radius = h * 0.85f,
            center = Offset(w * 0.65f, h * 0.30f)
        )

        val farRidge = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.18f, h * 0.48f)
            lineTo(w * 0.36f, h * 0.60f)
            lineTo(w * 0.58f, h * 0.34f)
            lineTo(w * 0.82f, h * 0.54f)
            lineTo(w, h * 0.40f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = farRidge,
            color = lerp(Color(0xFF10220D), glow, 0.18f).copy(alpha = 0.85f)
        )

        val nearRidge = Path().apply {
            moveTo(0f, h * 0.84f)
            lineTo(w * 0.24f, h * 0.62f)
            lineTo(w * 0.48f, h * 0.76f)
            lineTo(w * 0.72f, h * 0.52f)
            lineTo(w, h * 0.70f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = nearRidge,
            color = Color(0xFF060B06).copy(alpha = 0.94f)
        )
    }
}

@Composable
fun VertexSlantedBarsLogo(
    barWidth: Dp = 7.dp,
    barHeight: Dp = 19.dp,
    color: Color? = null
) {
    val palette = LocalVertexColors.current
    val barColor = color ?: palette.accent
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight)
                    .rotate(18f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                barColor,
                                barColor.copy(alpha = 0.68f + idx * 0.10f)
                            )
                        )
                    )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VertexTopBrandBar(
    isDark: Boolean,
    hasNotificationAlert: Boolean,
    profilePhotoPath: String = "",
    userName: String = "",
    onToggleDarkMode: () -> Unit,
    onLongPressThemeToggle: () -> Unit = {},
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    showRankBadge: Boolean = false,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {}
) {
    val palette = LocalVertexColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    ExecutingHeaderBarRow(
        modifier = Modifier.executingTopSafePadding(),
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val themeToggleInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (resolved.liteMode) palette.cardBg.copy(alpha = 1f) else palette.cardBg)
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .combinedClickable(
                            interactionSource = themeToggleInteraction,
                            indication = ripple(bounded = true, radius = 18.dp),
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
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (resolved.liteMode) palette.cardBg.copy(alpha = 1f) else palette.cardBg)
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .clickable(onClick = onNotificationsClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.a11y_notifications),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    if (hasNotificationAlert) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-7).dp, y = 7.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                }

                ExecutingHeaderAvatarButton(
                    profilePhotoPath = profilePhotoPath,
                    userName = userName,
                    size = 36.dp,
                    containerColor = palette.accentSoft,
                    borderColor = palette.cardBorder,
                    borderWidth = 1.dp,
                    tint = palette.accent,
                    contentDescription = stringResource(R.string.a11y_profile_settings),
                    onClick = onSettingsClick
                )
            }
        }
    )
}

@Composable
fun VertexGlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalVertexColors.current
    val resolved = ExecutingTheme.resolved
    val themeColors = ExecutingTheme.colors
    val cornerRadius = 22.dp
    val shape = RoundedCornerShape(cornerRadius)
    val glassActive = !resolved.liteMode && resolved.glassEnabled
    val alphaScale = if (glassActive) resolved.effectiveTransparency.coerceIn(0.46f, 0.96f) else 1f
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
                    Color.White.copy(alpha = (0.94f * alphaScale).coerceIn(0.55f, 0.98f)),
                    palette.cardBg.copy(alpha = (0.84f * alphaScale).coerceIn(0.48f, 0.94f)),
                    palette.cardSoft.copy(alpha = (0.76f * alphaScale).coerceIn(0.44f, 0.92f))
                )
            )
        }
    }

    val borderStroke = when {
        !glassActive -> BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) palette.accent.copy(alpha = 0.72f) else palette.cardBorder
        )
        highlighted -> BorderStroke(
            width = 1.4.dp,
            brush = Brush.verticalGradient(
                listOf(
                    palette.accent.copy(alpha = 0.88f),
                    palette.cardBorder.copy(alpha = 0.70f),
                    palette.accent.copy(alpha = 0.34f)
                )
            )
        )
        palette.isDark -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    palette.cardBorder.copy(alpha = 0.92f),
                    palette.cardBorder.copy(alpha = 0.55f)
                )
            )
        )
        else -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    themeColors.glassHighlight.copy(alpha = 0.88f),
                    palette.cardBorder.copy(alpha = 0.78f),
                    palette.accent.copy(alpha = 0.16f)
                )
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 5.dp else 7.dp) else 0.dp,
                shadowColor = if (palette.isDark) Color.Black.copy(alpha = 0.44f) else Color(0xFF0E180D).copy(alpha = 0.08f)
            )
            .clip(shape)
            .background(fillBrush)
            .then(
                if (sheenStrength > 0.01f) {
                    Modifier.drawBehind {
                        val rPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.36f * sheenStrength),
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
            .border(borderStroke, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

@Composable
fun VertexExecutionScoreCard(
    scorePercent: Int?,
    deltaLabel: String,
    barHeights: List<Float>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalVertexColors.current
    VertexGlassCard(modifier = modifier, highlighted = true, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!palette.isDark) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                listOf(palette.accentSoft.copy(alpha = 0f), palette.accentSoft.copy(alpha = 0.55f))
                            )
                        )
                    } else Modifier
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.a11y_execution_score),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.inkSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = scorePercent?.let { "$it%" } ?: "—",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.inkPrimary
                    )
                    val deltaColor = when {
                        deltaLabel.startsWith("▲") -> palette.accent
                        deltaLabel.startsWith("▼") -> Color(0xFFEF4444)
                        else -> palette.inkSecondary
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = deltaColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = deltaLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = deltaColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Rising neon equalizer bars matching 1172.png
            val bars = remember(barHeights) {
                if (barHeights.size >= 5) barHeights.takeLast(5) else listOf(0.28f, 0.42f, 0.56f, 0.72f, 0.94f)
            }
            Canvas(
                modifier = Modifier
                    .width(76.dp)
                    .height(44.dp)
            ) {
                val count = bars.size
                val slotW = size.width / count
                val barW = slotW * 0.56f
                bars.forEachIndexed { idx, frac ->
                    val clamped = frac.coerceIn(0.15f, 1f)
                    val h = size.height * clamped
                    val x = idx * slotW + (slotW - barW) / 2f
                    val alpha = 0.35f + (idx / (count - 1).coerceAtLeast(1).toFloat()) * 0.65f
                    drawRoundRect(
                        color = palette.accent.copy(alpha = alpha),
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun VertexHeroRing(
    progress: Float,
    centerLabel: String,
    subLabel: String,
    size: Dp = 90.dp
) {
    val palette = LocalVertexColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "vertex_hero_ring_progress"
    )
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 9.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = palette.cardBorder.copy(alpha = 0.7f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = palette.accent,
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val isNoData = centerLabel.equals("No Data", ignoreCase = true)
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isNoData) 13.sp else 16.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isNoData) palette.inkSecondary else palette.inkPrimary,
                maxLines = 1
            )
            if (subLabel.isNotBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

data class VertexCategoryStyle(
    val icon: ImageVector,
    val bgColor: Color,
    val iconTint: Color
)

fun vertexCategoryStyle(iconKey: String, category: String, isDark: Boolean, habitName: String = ""): VertexCategoryStyle {
    val k = "${iconKey.lowercase()} ${habitName.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> VertexCategoryStyle(
            Icons.Outlined.WaterDrop,
            if (isDark) Color(0xFF0A2433) else Color(0xFFE0F2FE),
            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        )
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k -> VertexCategoryStyle(
            Icons.Outlined.FitnessCenter,
            if (isDark) Color(0xFF33151D) else Color(0xFFFFE4E6),
            if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
        )
        "read" in k || "book" in k || "study" in k -> VertexCategoryStyle(
            Icons.Outlined.AutoStories,
            if (isDark) Color(0xFF102A17) else Color(0xFFDCFCE7),
            if (isDark) Color(0xFF7CFF1B) else Color(0xFF16A34A)
        )
        "medit" in k || "mind" in k || "breath" in k || "health" in k -> VertexCategoryStyle(
            Icons.Outlined.SelfImprovement,
            if (isDark) Color(0xFF21163A) else Color(0xFFF3E8FF),
            if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        )
        "journal" in k || "write" in k || "note" in k || "edit" in k -> VertexCategoryStyle(
            Icons.Outlined.EditNote,
            if (isDark) Color(0xFF21163A) else Color(0xFFF3E8FF),
            if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
        )
        "sleep" in k || "night" in k || "rest" in k || "moon" in k -> VertexCategoryStyle(
            Icons.Outlined.Nightlight,
            if (isDark) Color(0xFF2D200C) else Color(0xFFFEF3C7),
            if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        )
        "code" in k || "dev" in k || "build" in k -> VertexCategoryStyle(
            Icons.Outlined.Code,
            if (isDark) Color(0xFF0F203D) else Color(0xFFDBEAFE),
            if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        )
        "work" in k || "deep" in k || "focus" in k -> VertexCategoryStyle(
            Icons.Outlined.WorkOutline,
            if (isDark) Color(0xFF141D3D) else Color(0xFFE0E7FF),
            if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
        )
        "energy" in k || "habit" in k || "discipline" in k || "bolt" in k -> VertexCategoryStyle(
            Icons.Outlined.Bolt,
            if (isDark) Color(0xFF122810) else Color(0xFFDCFCE7),
            if (isDark) Color(0xFF7CFF1B) else Color(0xFF15803D)
        )
        else -> VertexCategoryStyle(
            Icons.Outlined.CheckCircle,
            if (isDark) Color(0xFF122810) else Color(0xFFDCFCE7),
            if (isDark) Color(0xFF7CFF1B) else Color(0xFF15803D)
        )
    }
}

@Composable
fun VertexCategoryTile(
    iconKey: String,
    category: String,
    size: Dp = 40.dp,
    habitName: String = "",
    emoji: String = "",
    colorKey: String = "",
    customColorHex: Long? = null
) {
    val palette = LocalVertexColors.current
    val style = remember(iconKey, category, habitName, palette.isDark) {
        vertexCategoryStyle(iconKey, category, palette.isDark, habitName)
    }
    val customTint = remember(colorKey, customColorHex, palette.isDark) {
        `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
            colorKey = colorKey,
            customColorHex = customColorHex,
            isDark = palette.isDark
        )
    }
    val tileBg = customTint?.copy(alpha = if (palette.isDark) 0.24f else 0.16f) ?: style.bgColor
    val iconRes = remember(iconKey, category, habitName) {
        fluentHabitIconRes(iconKey, category, habitName)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(tileBg),
        contentAlignment = Alignment.Center
    ) {
        if (emoji.isNotBlank()) {
            androidx.compose.material3.Text(
                text = emoji,
                fontSize = (size.value * 0.50f).sp
            )
        } else {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((size.value * 0.66f).dp)
            )
        }
    }
}

@Composable
fun VertexBottomNavBar(
    selectedTab: VertexTab,
    onSelectTab: (VertexTab) -> Unit,
    modifier: Modifier = Modifier,
    hostedInExternalPill: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    showFocusTab: Boolean = false,
    isFocusSelected: Boolean = false,
    onSelectFocus: () -> Unit = {}
) {
    val palette = LocalVertexColors.current
    val tabs = VertexTab.entries
    val items = remember(tabs, showFocusTab) {
        if (!showFocusTab) {
            tabs.map { EditionNavItem(it.label, it.unselectedIcon, it.unselectedIcon) }
        } else {
            listOf(
                EditionNavItem(VertexTab.HOME.label, VertexTab.HOME.unselectedIcon, VertexTab.HOME.unselectedIcon),
                EditionNavItem(VertexTab.CALENDAR.label, VertexTab.CALENDAR.unselectedIcon, VertexTab.CALENDAR.unselectedIcon),
                EditionNavItem("Focus", ExecutingNavbarIcons.Focus, ExecutingNavbarIcons.Focus),
                EditionNavItem(VertexTab.STATS.label, VertexTab.STATS.unselectedIcon, VertexTab.STATS.unselectedIcon),
                EditionNavItem(VertexTab.SETTINGS.label, VertexTab.SETTINGS.unselectedIcon, VertexTab.SETTINGS.unselectedIcon)
            )
        }
    }
    val selectedIndex = if (!showFocusTab) {
        tabs.indexOf(selectedTab).coerceAtLeast(0)
    } else if (isFocusSelected) {
        2
    } else {
        when (selectedTab) {
            VertexTab.HOME -> 0
            VertexTab.CALENDAR -> 1
            VertexTab.STATS -> 3
            VertexTab.SETTINGS -> 4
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
                    0 -> onSelectTab(VertexTab.HOME)
                    1 -> onSelectTab(VertexTab.CALENDAR)
                    2 -> onSelectFocus()
                    3 -> onSelectTab(VertexTab.STATS)
                    4 -> onSelectTab(VertexTab.SETTINGS)
                }
            }
        },
        containerColor = palette.navBg,
        containerBorderColor = palette.cardBorder,
        lensFillBrush = SolidColor(palette.accent.copy(alpha = 0.16f)),
        lensBorderBrush = SolidColor(palette.accent.copy(alpha = 0.50f)),
        activeContentColor = palette.accent,
        inactiveContentColor = palette.inkSecondary,
        containerCornerRadius = 999.dp,
        lensCornerRadius = 999.dp,
        horizontalMargin = 18.dp,
        verticalMargin = 10.dp,
        navHeight = 64.dp,
        shadowElevation = if (palette.isDark) 8.dp else 10.dp,
        iconSize = 22.dp,
        labelFontSize = 11.5.sp,
        hostedInExternalPill = hostedInExternalPill,
        onInteractionChanged = onInteractionChanged,
        modifier = modifier
    )
}

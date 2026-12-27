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

fun buildLuminaPalette(
    darkMode: Boolean,
    accentOverride: Color? = null
): LuminaPalette {
    val primaryAccent = accentOverride ?: if (darkMode) Color(0xFF8B5CF6) else Color(0xFF7C3AED)
    val secondaryAccent = if (accentOverride != null) {
        lerp(primaryAccent, if (darkMode) Color.White else Color(0xFF1E1B4B), 0.18f)
    } else if (darkMode) {
        Color(0xFF818CF8)
    } else {
        Color(0xFF6366F1)
    }
    return if (!darkMode) {
        LuminaPalette(
            isDark = false,
            bgTop = Color(0xFFF5F2FF),
            bgMid = Color(0xFFFAF9FF),
            bgBottom = Color(0xFFFFF8F2),
            cardBg = Color(0xB8FFFFFF),
            cardSoft = Color(0x99F3EEFF),
            cardBorder = Color(0xEBFFFFFF),
            navBg = Color(0xFFFFFFFF),
            inkPrimary = Color(0xFF171426),
            inkSecondary = Color(0xFF5A5472),
            inkMuted = Color(0xFF8E88A8),
            violet = primaryAccent,
            violetSoft = primaryAccent.copy(alpha = 0.14f),
            indigo = secondaryAccent,
            emerald = Color(0xFF16A34A),
            emeraldSoft = Color(0x9CD6FCE5),
            orange = Color(0xFFF97316),
            peachSoft = Color(0x9CFFE7D6),
            sky = Color(0xFF2563EB),
            pink = Color(0xFFEC4899),
            divider = Color(0x80DCD6F2)
        )
    } else {
        LuminaPalette(
            isDark = true,
            bgTop = Color.Black,
            bgMid = Color.Black,
            bgBottom = Color.Black,
            cardBg = Color(0xFF0A0A0D),
            cardSoft = Color(0xFF121218),
            cardBorder = Color(0x2AFFFFFF),
            navBg = Color(0xFF0A0A0D),
            inkPrimary = Color(0xFFF8F8FC),
            inkSecondary = Color(0xFFB4B4C4),
            inkMuted = Color(0xFF727286),
            violet = primaryAccent,
            violetSoft = primaryAccent.copy(alpha = 0.22f),
            indigo = secondaryAccent,
            emerald = Color(0xFF22C55E),
            emeraldSoft = Color(0x78153C2C),
            orange = Color(0xFFFB923C),
            peachSoft = Color(0x783E231D),
            sky = Color(0xFF60A5FA),
            pink = Color(0xFFF472B6),
            divider = Color(0xFF1F1F28)
        )
    }
}

val LocalLuminaColors = compositionLocalOf { buildLuminaPalette(false) }
val LocalLuminaBottomClearance = compositionLocalOf { 104.dp }

enum class LuminaTab(val label: String, val icon: ImageVector) {
    TODAY("Today", ExecutingNavbarIcons.Home),
    CALENDAR("Tasks", ExecutingNavbarIcons.Planner),
    INSIGHTS("Insights", ExecutingNavbarIcons.Insights),
    FOCUS("Focus", Icons.Outlined.Adjust),
    PROFILE("Profile", Icons.Outlined.AccountCircle)
}

@Composable
fun LuminaSunriseBackdrop(
    modifier: Modifier = Modifier,
    glowStyle: LuminaGlowStyle = ExecutingTheme.settings.luminaGlowStyle,
    glowIntensity: Float = ExecutingTheme.settings.luminaGlowIntensity,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLuminaColors.current
    val resolved = ExecutingTheme.resolved
    val clampedGlow = glowIntensity.coerceIn(0f, 1f)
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
            .background(
                if (palette.isDark) {
                    SolidColor(Color.Black)
                } else {
                    Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
                }
            )
    ) {
        if (palette.isDark) {
            // Pure #000000 AMOLED canvas with optional subtle White or Accent luminous glow
            if (glowStyle != LuminaGlowStyle.OFF && clampedGlow > 0.01f) {
                val glowColor = if (glowStyle == LuminaGlowStyle.ACCENT) palette.violet else Color.White
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = 0.14f * clampedGlow),
                                glowColor.copy(alpha = 0.05f * clampedGlow),
                                glowColor.copy(alpha = 0f)
                            ),
                            center = Offset(w * 0.72f, h * 0.14f),
                            radius = w * 0.62f
                        ),
                        center = Offset(w * 0.72f, h * 0.14f),
                        radius = w * 0.62f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = 0.09f * clampedGlow),
                                glowColor.copy(alpha = 0.03f * clampedGlow),
                                glowColor.copy(alpha = 0f)
                            ),
                            center = Offset(w * 0.22f, h * 0.78f),
                            radius = w * 0.56f
                        ),
                        center = Offset(w * 0.22f, h * 0.78f),
                        radius = w * 0.56f
                    )
                }
            }
        } else {
            // Clean restrained pastel sunrise mist for crisp light contrast
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x52C7D2FE), Color(0x1EE0E7FF), Color(0x1EE0E7FF).copy(alpha = 0f)),
                        center = Offset(w * 0.14f, h * 0.22f),
                        radius = w * 0.62f
                    ),
                    center = Offset(w * 0.14f, h * 0.22f),
                    radius = w * 0.62f
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x4DFFDEC8), Color(0x1AFDE8D7), Color(0x1AFDE8D7).copy(alpha = 0f)),
                        center = Offset(w * 0.86f, h * 0.44f),
                        radius = w * 0.58f
                    ),
                    center = Offset(w * 0.86f, h * 0.44f),
                    radius = w * 0.58f
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x46DDD6FE), Color(0x16BAE6FD), Color(0x16BAE6FD).copy(alpha = 0f)),
                        center = Offset(w * 0.20f, h * 0.74f),
                        radius = w * 0.62f
                    ),
                    center = Offset(w * 0.20f, h * 0.74f),
                    radius = w * 0.62f
                )
            }

            // Top mountain sunrise silhouette
            Canvas(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                val w = size.width
                val h = size.height

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xB8FFE6B3),
                            Color(0x52FFD2BC),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.68f, h * 0.42f),
                        radius = w * 0.44f
                    ),
                    center = Offset(w * 0.68f, h * 0.42f),
                    radius = w * 0.44f
                )

                val backRidge = Path().apply {
                    moveTo(0f, h * 0.58f)
                    lineTo(w * 0.18f, h * 0.42f)
                    lineTo(w * 0.40f, h * 0.52f)
                    lineTo(w * 0.64f, h * 0.36f)
                    lineTo(w * 0.86f, h * 0.46f)
                    lineTo(w, h * 0.38f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = backRidge,
                    brush = Brush.verticalGradient(
                        listOf(Color(0x50C4B5FD), Color(0x00FAF9FF))
                    )
                )

                val frontRidge = Path().apply {
                    moveTo(0f, h * 0.66f)
                    lineTo(w * 0.28f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.60f)
                    lineTo(w * 0.78f, h * 0.46f)
                    lineTo(w, h * 0.56f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = frontRidge,
                    brush = Brush.verticalGradient(
                        listOf(Color(0x42DDD6FE), Color(0x00FAF9FF))
                    )
                )
            }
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
                listOf(palette.indigo.copy(alpha = 0.35f), palette.indigo.copy(alpha = 0f))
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
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)

    if (resolved.liteMode || !resolved.glassEnabled) {
        val solidColor = if (!palette.isDark) Color.White else palette.cardBg
        val flatBorder = borderColor ?: palette.cardBorder
        Surface(
            modifier = modifier
                .clip(shape)
                .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
            shape = shape,
            color = solidColor,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, flatBorder)
        ) {
            Box(content = content)
        }
        return
    }

    val glowStyle = ExecutingTheme.settings.luminaGlowStyle
    val glowIntensity = ExecutingTheme.settings.luminaGlowIntensity.coerceIn(0f, 1f)
    val alphaScale = resolved.effectiveTransparency.coerceIn(0.42f, 0.99f)
    val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
    val sheenScale = (0.45f + 0.55f * blurNorm) * resolved.effectiveGlassIntensity

    val fillBrush = remember(palette.isDark, tint, alphaScale) {
        if (tint != null && !palette.isDark) {
            Brush.linearGradient(
                listOf(
                    tint.copy(alpha = (0.72f * alphaScale).coerceIn(0.32f, 0.96f)),
                    Color.White.copy(alpha = (0.62f * alphaScale).coerceIn(0.28f, 0.95f)),
                    tint.copy(alpha = (0.52f * alphaScale).coerceIn(0.24f, 0.92f))
                )
            )
        } else if (!palette.isDark) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = (0.90f * alphaScale).coerceIn(0.46f, 0.98f)),
                    Color.White.copy(alpha = (0.76f * alphaScale).coerceIn(0.38f, 0.95f)),
                    Color(0xFFF6F3FF).copy(alpha = (0.64f * alphaScale).coerceIn(0.32f, 0.92f))
                )
            )
        } else {
            SolidColor(Color(0xFF0A0A0E).copy(alpha = alphaScale))
        }
    }

    val specularBorderBrush = remember(palette.isDark, borderColor, glowStyle, glowIntensity, palette.violet) {
        if (!palette.isDark) {
            val mid = borderColor?.copy(alpha = 0.68f) ?: Color(0xFFDCD3F8).copy(alpha = 0.62f)
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    mid,
                    Color.White.copy(alpha = 0.82f)
                )
            )
        } else {
            val glowBase = when (glowStyle) {
                LuminaGlowStyle.WHITE -> Color.White
                LuminaGlowStyle.ACCENT -> palette.violet
                LuminaGlowStyle.OFF -> Color.White
            }
            val glowEdgeAlpha = if (glowStyle == LuminaGlowStyle.OFF) 0.12f else (0.14f + 0.24f * glowIntensity)
            val mid = borderColor?.copy(alpha = 0.45f) ?: glowBase.copy(alpha = glowEdgeAlpha * 0.55f)
            Brush.linearGradient(
                listOf(
                    glowBase.copy(alpha = glowEdgeAlpha),
                    mid,
                    glowBase.copy(alpha = glowEdgeAlpha * 0.65f)
                )
            )
        }
    }

    val baseMod = modifier
        .outwardGlassShadow(
            cornerRadius = cornerRadius,
            elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 7.dp else 10.dp) else 0.dp,
            shadowColor = if (palette.isDark) Color.Black.copy(alpha = 0.44f) else palette.violet.copy(alpha = 0.14f)
        )
        .clip(shape)
        .background(fillBrush)
        .then(
            if (sheenScale > 0.01f && !palette.isDark) {
                Modifier.drawBehind {
                    val rPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.44f * sheenScale), Color.White.copy(alpha = 0f)),
                            startY = 0f,
                            endY = size.height * 0.50f
                        ),
                        cornerRadius = CornerRadius(rPx, rPx)
                    )
                }
            } else Modifier
        )
        .border(BorderStroke(1.dp, specularBorderBrush), shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = baseMod, content = content)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LuminaTopHeader(
    profilePhotoPath: String,
    hasPendingReminders: Boolean,
    onToggleTheme: () -> Unit = {},
    onLongPressThemeToggle: () -> Unit = {},
    onBellClick: () -> Unit,
    onAvatarClick: () -> Unit,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {}
) {
    val palette = LocalLuminaColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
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
        centerBadge = {
            HomeRankHeaderBadge(
                rankingState = rankingState,
                rewardsSnapshot = rewardsSnapshot,
                isDark = palette.isDark,
                onClick = onOpenRanksAndRewards,
                fillWidth = false
            )
        },
        rightContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val themeToggleInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .outwardGlassShadow(
                            cornerRadius = 18.dp,
                            elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 4.dp else 6.dp) else 0.dp,
                            shadowColor = palette.violet.copy(alpha = 0.14f)
                        )
                        .clip(CircleShape)
                        .background(
                            if (resolved.liteMode || !resolved.glassEnabled) {
                                if (palette.isDark) Color(0xFF1F1940) else Color.White
                            } else {
                                Color.Transparent
                            }
                        )
                        .let { m ->
                            if (resolved.liteMode || !resolved.glassEnabled) m else m.background(
                                Brush.linearGradient(
                                    if (!palette.isDark) {
                                        listOf(Color.White.copy(alpha = 0.86f), Color.White.copy(alpha = 0.62f))
                                    } else {
                                        listOf(Color(0xFF332B62).copy(alpha = 0.72f), Color(0xFF1E193D).copy(alpha = 0.58f))
                                    }
                                )
                            )
                        }
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .combinedClickable(
                            interactionSource = themeToggleInteraction,
                            indication = ripple(bounded = true, radius = 18.dp),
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
                        tint = palette.violet,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .outwardGlassShadow(
                            cornerRadius = 18.dp,
                            elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 4.dp else 6.dp) else 0.dp,
                            shadowColor = palette.violet.copy(alpha = 0.14f)
                        )
                        .clip(CircleShape)
                        .background(
                            if (resolved.liteMode || !resolved.glassEnabled) {
                                if (palette.isDark) Color(0xFF1F1940) else Color.White
                            } else {
                                Color.Transparent
                            }
                        )
                        .let { m ->
                            if (resolved.liteMode || !resolved.glassEnabled) m else m.background(
                                Brush.linearGradient(
                                    if (!palette.isDark) {
                                        listOf(Color.White.copy(alpha = 0.86f), Color.White.copy(alpha = 0.62f))
                                    } else {
                                        listOf(Color(0xFF332B62).copy(alpha = 0.72f), Color(0xFF1E193D).copy(alpha = 0.58f))
                                    }
                                )
                            )
                        }
                        .border(
                            1.dp,
                            if (resolved.liteMode) {
                                Brush.linearGradient(listOf(palette.cardBorder, palette.cardBorder))
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (palette.isDark) 0.32f else 0.95f),
                                        Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.45f)
                                    )
                                )
                            },
                            CircleShape
                        )
                        .clickable(onClick = onBellClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.a11y_reminders),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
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
                        .outwardGlassShadow(
                            cornerRadius = 18.dp,
                            elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 4.dp else 6.dp) else 0.dp,
                            shadowColor = palette.violet.copy(alpha = 0.18f)
                        )
                        .clip(CircleShape)
                        .background(if (resolved.liteMode) palette.cardBg else palette.violetSoft)
                        .border(
                            1.5.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.45f else 0.95f),
                                    palette.violet.copy(alpha = 0.45f)
                                )
                            ),
                            CircleShape
                        )
                        .clickable(onClick = onAvatarClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap!!.asImageBitmap(),
                            contentDescription = stringResource(R.string.a11y_profile),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = stringResource(R.string.a11y_profile),
                            tint = palette.violet,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    )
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
    val policy = ExecutingTheme.motionPolicy
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.contentSpec(policy),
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
            val isNoData = percentText.equals("No Data", ignoreCase = true)
            Text(
                text = percentText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isNoData) 15.sp else 23.sp
                ),
                color = if (isNoData) palette.inkSecondary else palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary,
                maxLines = 1
            )
            if (deltaText != null) {
                val resolvedDeltaColor = when {
                    deltaText.startsWith("↓") -> palette.orange
                    deltaText.startsWith("↑") -> palette.emerald
                    else -> palette.inkSecondary
                }
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = resolvedDeltaColor
                )
            }
        }
    }
}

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

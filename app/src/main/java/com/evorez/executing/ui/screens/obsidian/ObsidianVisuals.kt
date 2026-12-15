package com.evorez.executing.ui.screens.obsidian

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.graphics.Path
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
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.outwardGlassShadow
import com.evorez.executing.ui.navigation.EditionNavItem
import com.evorez.executing.ui.navigation.EditionSlidingNavBar
import com.evorez.executing.ui.navigation.ExecutingNavbarIcons
import com.evorez.executing.ui.rewards.TopCenterRewardsDiamondSlot
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class ObsidianColors(
    val isDark: Boolean,
    val amoledBlack: Boolean,
    val canvasBg: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val flameOrange: Color,
    val navBg: Color,
    val gold: Color = Color(0xFFF5C451),
    val goldSoft: Color = Color(0x26F5C451),
    val emerald: Color = Color(0xFF34D399),
    val rose: Color = Color(0xFFFB7185)
)

fun obsidianColorsFor(
    isDark: Boolean,
    amoledBlack: Boolean = true,
    glassIntensity: Float = 0.85f
): ObsidianColors {
    val cardAlpha = (0.78f + glassIntensity.coerceIn(0f, 1f) * 0.20f)
    return if (isDark) {
        val baseCanvas = if (amoledBlack) Color(0xFF000000) else Color(0xFF06060B)
        val rawAccent = Color(0xFFA78BFA)
        val gold = Color(0xFFF5C451)
        ObsidianColors(
            isDark = true,
            amoledBlack = amoledBlack,
            canvasBg = baseCanvas,
            cardBg = Color(0xFF11101C).copy(alpha = cardAlpha),
            cardSoft = Color(0xFF1A1829),
            cardBorder = Color(0xFF2E2A44),
            accent = rawAccent,
            accentBright = Color(0xFFC4B5FD),
            accentDeep = Color(0xFF4C1D95),
            accentSoft = rawAccent.copy(alpha = 0.18f),
            onAccent = Color(0xFF0C0914),
            inkPrimary = Color(0xFFF7F5FC),
            inkSecondary = Color(0xFFB5ADC9),
            inkMuted = Color(0xFF776F8E),
            flameOrange = Color(0xFFF59E0B),
            navBg = Color(0xFF0B0A12),
            gold = gold,
            goldSoft = gold.copy(alpha = 0.16f),
            emerald = Color(0xFF34D399),
            rose = Color(0xFFFB7185)
        )
    } else {
        val rawAccent = Color(0xFF6D28D9)
        val gold = Color(0xFFC58917)
        ObsidianColors(
            isDark = false,
            amoledBlack = false,
            canvasBg = Color(0xFFF7F5FA),
            cardBg = Color(0xFFFFFFFF).copy(alpha = 0.96f),
            cardSoft = Color(0xFFEEEAF6),
            cardBorder = Color(0xFFDCD4EC),
            accent = rawAccent,
            accentBright = Color(0xFF8B5CF6),
            accentDeep = Color(0xFF3B0764),
            accentSoft = rawAccent.copy(alpha = 0.12f),
            onAccent = Color.White,
            inkPrimary = Color(0xFF15121F),
            inkSecondary = Color(0xFF5A5270),
            inkMuted = Color(0xFF8A81A1),
            flameOrange = Color(0xFFD97706),
            navBg = Color.White,
            gold = gold,
            goldSoft = gold.copy(alpha = 0.13f),
            emerald = Color(0xFF059669),
            rose = Color(0xFFE11D48)
        )
    }
}

val LocalObsidianColors = compositionLocalOf { obsidianColorsFor(isDark = true) }

enum class ObsidianTab(val label: String) {
    HOME("Home"),
    HABITS("Tasks"),
    INSIGHTS("Insights"),
    FOCUS("Focus"),
    SETTINGS("Settings")
}

@Composable
fun ObsidianBackdropCanvas(
    backdropStyle: String = "VIOLET_MOUNTAINS",
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val resolved = ExecutingTheme.resolved
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.canvasBg)
        if (resolved.liteMode || !resolved.illustrationsEnabled) return@Canvas

        val primaryGlow = when (backdropStyle) {
            "DEEP_BLUE" -> Color(0xFF38BDF8)
            "VIOLET_NEBULA" -> Color(0xFFC084FC)
            else -> palette.gold
        }
        val secondaryGlow = when (backdropStyle) {
            "DEEP_BLUE" -> Color(0xFF6366F1)
            "VIOLET_NEBULA" -> Color(0xFFF5C451)
            else -> palette.accent
        }

        // Top-right champagne/amethyst aurora bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = if (palette.isDark) 0.16f else 0.09f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.85f, size.height * 0.10f),
                radius = size.width * 0.80f
            ),
            radius = size.width * 0.80f,
            center = Offset(size.width * 0.85f, size.height * 0.10f)
        )

        // Mid-left smoked amethyst sheen
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = if (palette.isDark) 0.15f else 0.08f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.14f, size.height * 0.36f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.14f, size.height * 0.36f)
        )

        // Architectural faceted obsidian prism planes at bottom horizon
        val facetA = Path().apply {
            moveTo(0f, size.height * 0.62f)
            lineTo(size.width * 0.48f, size.height * 0.48f)
            lineTo(size.width, size.height * 0.58f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = facetA,
            brush = Brush.verticalGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = if (palette.isDark) 0.08f else 0.05f),
                    Color.Transparent
                ),
                startY = size.height * 0.48f,
                endY = size.height
            )
        )

        val facetB = Path().apply {
            moveTo(0f, size.height * 0.74f)
            lineTo(size.width * 0.32f, size.height * 0.64f)
            lineTo(size.width * 0.72f, size.height * 0.72f)
            lineTo(size.width, size.height * 0.63f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = facetB,
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (palette.isDark) Color(0xFF0A0911).copy(alpha = 0.88f)
                    else Color(0xFFE7E2F4).copy(alpha = 0.50f),
                    Color.Transparent
                ),
                startY = size.height * 0.63f,
                endY = size.height
            )
        )

        // Precision champagne hairline bevel across the obsidian prism ridge
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    primaryGlow.copy(alpha = if (palette.isDark) 0.30f else 0.18f),
                    secondaryGlow.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, size.height * 0.62f),
            end = Offset(size.width * 0.48f, size.height * 0.48f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
fun ObsidianMountainHeroArt(
    backdropStyle: String = "VIOLET_MOUNTAINS",
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val accent = accentOverride ?: when (backdropStyle) {
        "DEEP_BLUE" -> Color(0xFF38BDF8)
        "VIOLET_NEBULA" -> Color(0xFFC084FC)
        else -> palette.gold
    }
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    lerp(Color(0xFF08070F), accent, 0.20f),
                    lerp(Color(0xFF141124), palette.accent, 0.18f),
                    Color(0xFF050509)
                )
            )
        )

        val orbCenter = Offset(size.width * 0.76f, size.height * 0.28f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.52f), palette.accent.copy(alpha = 0.25f), Color.Transparent),
                center = orbCenter,
                radius = size.minDimension * 0.40f
            ),
            radius = size.minDimension * 0.40f,
            center = orbCenter
        )

        val prismBack = Path().apply {
            moveTo(0f, size.height * 0.76f)
            lineTo(size.width * 0.28f, size.height * 0.42f)
            lineTo(size.width * 0.56f, size.height * 0.60f)
            lineTo(size.width * 0.80f, size.height * 0.34f)
            lineTo(size.width, size.height * 0.52f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = prismBack,
            brush = Brush.verticalGradient(
                colors = listOf(lerp(Color(0xFF1D1830), accent, 0.22f), Color(0xFF090810))
            )
        )

        val prismFront = Path().apply {
            moveTo(0f, size.height * 0.88f)
            lineTo(size.width * 0.22f, size.height * 0.64f)
            lineTo(size.width * 0.50f, size.height * 0.78f)
            lineTo(size.width * 0.74f, size.height * 0.54f)
            lineTo(size.width, size.height * 0.68f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = prismFront,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF12101D), Color(0xFF050408))
            )
        )

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.75f), Color.Transparent)
            ),
            start = Offset(size.width * 0.22f, size.height * 0.64f),
            end = Offset(size.width * 0.74f, size.height * 0.54f),
            strokeWidth = 1.6.dp.toPx()
        )
    }
}

@Composable
fun ObsidianTopBrandBar(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onLongPressThemeToggle: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onQuickAdd: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .executingTopSafePadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(palette.gold.copy(alpha = 0.26f), palette.accentDeep.copy(alpha = 0.75f))
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(palette.gold.copy(alpha = 0.75f), palette.accent.copy(alpha = 0.45f))),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Diamond,
                    contentDescription = null,
                    tint = palette.gold,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = "Executing",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.2.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "OBSIDIAN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    ),
                    color = palette.gold
                )
            }
        }

        TopCenterRewardsDiamondSlot(modifier = Modifier.align(Alignment.Center))

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ObsidianCircleIconButton(
                icon = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = "Toggle Dark or Light Mode. Long press to open Appearance Studio",
                onClick = onToggleTheme,
                onLongClick = {
                    haptics.segmentSwitch()
                    onLongPressThemeToggle()
                }
            )
            ObsidianCircleIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                onClick = onOpenNotifications
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(palette.gold, lerp(palette.gold, palette.accent, 0.45f))))
                    .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape)
                    .clickable(onClick = onQuickAdd),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add Task or Habit",
                    tint = Color(0xFF100C18),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ObsidianCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    tint: Color? = null,
    size: Dp = 34.dp
) {
    val palette = LocalObsidianColors.current
    val resolved = ExecutingTheme.resolved
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (resolved.liteMode) palette.cardSoft.copy(alpha = 1f) else palette.cardSoft.copy(alpha = 0.88f))
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.70f),
                        palette.cardBorder
                    )
                ),
                CircleShape
            )
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: palette.inkPrimary,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun ObsidianGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    highlighted: Boolean = false,
    goldAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalObsidianColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(cornerRadius)
    val glassActive = !resolved.liteMode && resolved.glassEnabled
    val alphaScale = if (glassActive) resolved.effectiveTransparency.coerceIn(0.48f, 0.96f) else 1f
    val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
    val sheenStrength = if (glassActive) (0.55f + 0.45f * blurNorm) * resolved.effectiveGlassIntensity else 0f

    val fillBrush = remember(palette.isDark, palette.cardBg, palette.cardSoft, alphaScale, glassActive) {
        if (!glassActive) {
            SolidColor(palette.cardBg.copy(alpha = 1f))
        } else if (palette.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF1B1928).copy(alpha = (0.88f * alphaScale).coerceIn(0.44f, 0.95f)),
                    palette.cardBg.copy(alpha = (0.80f * alphaScale).coerceIn(0.38f, 0.92f)),
                    Color(0xFF0A0910).copy(alpha = (0.88f * alphaScale).coerceIn(0.44f, 0.95f))
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (0.96f * alphaScale).coerceIn(0.60f, 0.99f)),
                    palette.cardBg.copy(alpha = (0.88f * alphaScale).coerceIn(0.54f, 0.96f)),
                    palette.cardSoft.copy(alpha = (0.80f * alphaScale).coerceIn(0.48f, 0.92f))
                )
            )
        }
    }

    val borderStroke = when {
        !glassActive -> BorderStroke(
            width = if (highlighted || goldAccent) 1.3.dp else 1.dp,
            color = when {
                goldAccent -> palette.gold.copy(alpha = 0.72f)
                highlighted -> palette.accent
                else -> palette.cardBorder
            }
        )
        goldAccent -> BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                listOf(palette.gold.copy(alpha = 0.78f), palette.accent.copy(alpha = 0.45f), palette.cardBorder)
            )
        )
        highlighted -> BorderStroke(
            width = 1.35.dp,
            brush = Brush.verticalGradient(
                listOf(palette.accentBright.copy(alpha = 0.85f), palette.gold.copy(alpha = 0.45f))
            )
        )
        else -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.86f),
                    palette.cardBorder.copy(alpha = 0.85f),
                    palette.gold.copy(alpha = if (palette.isDark) 0.14f else 0.12f)
                )
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .outwardGlassShadow(
                cornerRadius = cornerRadius,
                elevation = if (resolved.shadowsEnabled) (if (palette.isDark) 7.dp else 8.dp) else 0.dp,
                shadowColor = if (palette.isDark) Color(0xFF000000).copy(alpha = 0.42f) else Color(0xFF15121F).copy(alpha = 0.08f)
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
                                    Color.White.copy(alpha = (if (palette.isDark) 0.09f else 0.34f) * sheenStrength),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.42f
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

/**
 * Precision Chronograph Dial Progress Ring — 24 outer radial watch ticks + gold-to-amethyst arc.
 */
@Composable
fun ObsidianProgressRing(
    completed: Int,
    total: Int,
    size: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    val targetRatio = if (total > 0) (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val ratio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "obsidian_ring_progress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = this.size.minDimension * 0.48f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // 24 precision chronograph dial ticks
            val tickCount = 24
            for (i in 0 until tickCount) {
                val angleDeg = i * (360f / tickCount) - 90f
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 6 == 0
                val innerTickR = outerR - (if (isMajor) 7.dp.toPx() else 4.dp.toPx())
                val tickFilled = (i.toFloat() / tickCount.toFloat()) <= ratio && ratio > 0.01f
                drawLine(
                    color = when {
                        tickFilled -> palette.gold.copy(alpha = if (isMajor) 0.95f else 0.70f)
                        isMajor -> palette.inkMuted.copy(alpha = 0.55f)
                        else -> palette.cardBorder.copy(alpha = 0.70f)
                    },
                    start = Offset(
                        center.x + (innerTickR * cos(rad)).toFloat(),
                        center.y + (innerTickR * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(rad)).toFloat(),
                        center.y + (outerR * sin(rad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val ringInset = 13.dp.toPx()
            val strokeWidth = 9.5.dp.toPx()
            val arcSize = Size(this.size.width - ringInset * 2f, this.size.height - ringInset * 2f)
            val topLeft = Offset(ringInset, ringInset)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.gold.copy(alpha = 0.14f), palette.accent.copy(alpha = 0.08f), Color.Transparent),
                    center = center,
                    radius = outerR * 0.95f
                ),
                radius = outerR * 0.95f,
                center = center
            )

            drawArc(
                color = palette.cardSoft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (ratio > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            palette.accent,
                            palette.accentBright,
                            palette.gold,
                            palette.emerald,
                            palette.accent
                        )
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * ratio,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            if (total == 0) {
                Text(
                    text = "Idle",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (size < 130.dp) 13.sp else 17.sp
                    ),
                    color = palette.inkSecondary,
                    maxLines = 1
                )
                Text(
                    text = "No tasks",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted,
                    maxLines = 1
                )
            } else {
                val pct = ((completed.toFloat() / total.toFloat()) * 100f).toInt()
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        fontSize = if (size < 130.dp) 18.sp else 23.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "$completed / $total",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.gold
                )
            }
        }
    }
}

@Composable
fun ObsidianBottomNavBar(
    selectedTab: ObsidianTab,
    onSelectTab: (ObsidianTab) -> Unit,
    modifier: Modifier = Modifier,
    hostedInExternalPill: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val palette = LocalObsidianColors.current
    val tabs = ObsidianTab.entries
    val items = remember {
        tabs.map { tab ->
            when (tab) {
                ObsidianTab.HOME -> EditionNavItem(tab.label, ExecutingNavbarIcons.Home, ExecutingNavbarIcons.Home)
                ObsidianTab.HABITS -> EditionNavItem(tab.label, ExecutingNavbarIcons.Habits, ExecutingNavbarIcons.Habits)
                ObsidianTab.INSIGHTS -> EditionNavItem(tab.label, ExecutingNavbarIcons.Insights, ExecutingNavbarIcons.Insights)
                ObsidianTab.FOCUS -> EditionNavItem(tab.label, Icons.Outlined.Timer, Icons.Outlined.Timer)
                ObsidianTab.SETTINGS -> EditionNavItem(tab.label, Icons.Outlined.Settings, Icons.Outlined.Settings)
            }
        }
    }
    EditionSlidingNavBar(
        items = items,
        selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
        onSelectIndex = { idx -> onSelectTab(tabs[idx]) },
        containerColor = palette.navBg,
        containerBorderColor = palette.cardBorder,
        lensFillBrush = Brush.verticalGradient(
            listOf(
                palette.gold.copy(alpha = 0.22f),
                palette.accent.copy(alpha = 0.18f)
            )
        ),
        lensBorderBrush = SolidColor(palette.gold.copy(alpha = 0.45f)),
        activeContentColor = palette.gold,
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

fun obsidianCategoryIcon(category: String, iconKey: String = "", habitName: String = ""): ImageVector {
    val k = "${iconKey.lowercase()} ${habitName.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "fitness" in k || "workout" in k || "train" in k || "gym" in k -> Icons.Outlined.FitnessCenter
        "learn" in k || "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "cod" in k || "tech" in k || "deep work" in k -> Icons.Outlined.Code
        "mind" in k || "medit" in k || "spirit" in k || "health" in k -> Icons.Outlined.SelfImprovement
        "nutrit" in k || "diet" in k || "food" in k -> Icons.Outlined.Restaurant
        "journal" in k || "reflect" in k || "edit" in k -> Icons.Outlined.EditNote
        "work" in k || "career" in k || "focus" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Bolt
    }
}

fun obsidianGoalTitle(title: String, maxChars: Int = 14): String =
    if (title.length <= maxChars) title else title.take(maxChars - 1) + "…"

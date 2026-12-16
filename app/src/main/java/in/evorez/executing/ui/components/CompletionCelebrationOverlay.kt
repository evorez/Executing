package `in`.evorez.executing.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.screens.aura.AuraCard
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.LocalLuminaColors
import `in`.evorez.executing.ui.screens.lumina.LuminaGlassCard
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.LocalMochiColors
import `in`.evorez.executing.ui.screens.mochi.MochiClayButton
import `in`.evorez.executing.ui.screens.mochi.MochiClayCard
import `in`.evorez.executing.ui.screens.mochi.MochiClayFlame3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayTrophy3D
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.CyberChamferShape
import `in`.evorez.executing.ui.screens.neon.LocalNeonColors
import `in`.evorez.executing.ui.screens.neon.NeonChamferButton
import `in`.evorez.executing.ui.screens.neon.NeonGlassCard
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.LocalVertexColors
import `in`.evorez.executing.ui.screens.vertex.VertexGlassCard
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.delay

object CompletionCelebrationPolicy {
    fun shouldTrigger(
        onboardingCompleted: Boolean,
        previous: Pair<Int, Int>?,
        current: Pair<Int, Int>
    ): Boolean {
        if (!onboardingCompleted || previous == null) return false
        val (prevDone, prevTotal) = previous
        val (done, total) = current
        return prevTotal > 0 &&
            prevDone < prevTotal &&
            total > 0 &&
            done == total &&
            done >= prevDone
    }
}

object StreakMilestonePolicy {
    fun isSeventhDayMilestone(streakDays: Int): Boolean =
        streakDays >= 7 && streakDays % 7 == 0

    fun highestNewlyReachedSeventhDayMilestone(
        onboardingCompleted: Boolean,
        previousStreaks: Map<Long, Int>?,
        currentStreaks: Map<Long, Int>
    ): Int? {
        if (!onboardingCompleted || previousStreaks == null) return null
        var highest: Int? = null
        for ((habitId, current) in currentStreaks) {
            val prev = previousStreaks[habitId] ?: 0
            if (current > prev && isSeventhDayMilestone(current)) {
                if (highest == null || current > highest) {
                    highest = current
                }
            }
        }
        return highest
    }
}

@Composable
private fun ThemedCelebrationTrophyCup(
    pedestalTop: Color,
    pedestalBottom: Color,
    cupColors: List<Color> = listOf(Color(0xFFFFE57D), Color(0xFFF9B82C), Color(0xFFE69415)),
    handleColor: Color = Color(0xFFF5B731),
    stemColor: Color = Color(0xFFE79F20),
    checkColor: Color = Color.White,
    size: Dp = 104.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reduced = ExecutingTheme.reduceMotion
    val bounce = remember { Animatable(if (animate && !reduced) 0.72f else 1f) }
    LaunchedEffect(animate, reduced) {
        if (animate && !reduced) {
            bounce.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 360f))
        } else {
            bounce.snapTo(1f)
        }
    }
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Theme-matched pedestal disc
        drawOval(
            brush = Brush.verticalGradient(listOf(pedestalTop, pedestalBottom)),
            topLeft = Offset(w * 0.20f, h * 0.78f),
            size = Size(w * 0.60f, h * 0.14f)
        )
        // Trophy handles
        val handleStroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        drawArc(
            color = handleColor,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        drawArc(
            color = handleColor,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        // Stem
        drawRoundRect(
            color = stemColor,
            topLeft = Offset(w * 0.43f, h * 0.60f),
            size = Size(w * 0.14f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // Cup body
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.18f)
            cubicTo(w * 0.76f, h * 0.54f, w * 0.64f, h * 0.66f, w * 0.50f, h * 0.66f)
            cubicTo(w * 0.36f, h * 0.66f, w * 0.24f, h * 0.54f, w * 0.24f, h * 0.18f)
            close()
        }
        drawPath(
            cup,
            brush = Brush.linearGradient(
                colors = cupColors,
                start = Offset(w * 0.24f, h * 0.18f),
                end = Offset(w * 0.76f, h * 0.66f)
            )
        )
        // Embossed checkmark on cup
        val check = Path().apply {
            moveTo(w * 0.39f, h * 0.40f)
            lineTo(w * 0.47f, h * 0.49f)
            lineTo(w * 0.63f, h * 0.31f)
        }
        drawPath(
            check,
            color = checkColor,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Centered theme-styled completion & 7-day fire streak celebration card across all editions
 * (without full-screen polygon/circle overlay effects).
 */
@Composable
fun CompletionCelebrationOverlay(
    visible: Boolean,
    completedCount: Int,
    burstId: Int,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    streakCount: Int = 0,
    isFireMilestone: Boolean = StreakMilestonePolicy.isSeventhDayMilestone(streakCount),
    triggeredByAllComplete: Boolean = true,
    edition: AppEdition = ExecutingTheme.resolved.edition,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val fireMode = isFireMilestone || StreakMilestonePolicy.isSeventhDayMilestone(streakCount)

    LaunchedEffect(visible, burstId, reducedMotion, fireMode) {
        if (!visible) return@LaunchedEffect
        haptics.celebration()
        delay(
            when {
                reducedMotion -> 2300L
                fireMode -> 3100L
                else -> 2700L
            }
        )
        onDismiss()
    }

    val titleText = when {
        fireMode -> "$streakCount-Day Fire Streak!"
        edition == AppEdition.MOCHI -> "Great Work!"
        edition == AppEdition.VERTEX -> "TARGET LOCKED · 100%"
        edition == AppEdition.NEON -> "OVERDRIVE · 100%"
        edition == AppEdition.LUMINA -> "Day Complete!"
        edition == AppEdition.AURA -> "100% Execution!"
        edition == AppEdition.VANGUARD -> "MISSION COMPLETE!"
        edition == AppEdition.IRON_REALM -> "REALM CONQUERED!"
        else -> "100% Daily Execution!"
    }
    val subtitleText = when {
        fireMode && triggeredByAllComplete && completedCount > 0 ->
            "Week ${streakCount / 7} milestone ignited — all $completedCount tasks done!"
        fireMode ->
            "Week ${streakCount / 7} milestone ignited — keep the flame alive!"
        completedCount == 1 ->
            "You've completed your habit today."
        else ->
            "You've completed all your habits today."
    }
    val badgeText = if (streakCount > 0) "$streakCount Day Streak" else "$completedCount Habits Done"
    val buttonLabel = if (fireMode) "Keep Blazing" else "Awesome"

    val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
    val glassNorm = resolved.effectiveGlassIntensity.coerceIn(0f, 1f)
    val transparencyBoost = (1f - resolved.effectiveTransparency).coerceIn(0f, 0.65f)
    val glassScrimStrength = (0.34f + 0.38f * blurNorm + 0.24f * glassNorm + 0.42f * transparencyBoost)
        .coerceIn(0.24f, 1f)
    val backdropScrimColor = when {
        resolved.liteMode || !resolved.glassEnabled ->
            Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f)
        colors.isDark ->
            Color(0xFF0A0D16).copy(alpha = (0.38f + 0.34f * glassScrimStrength).coerceIn(0.32f, 0.72f))
        else ->
            colors.background.copy(alpha = (0.28f + 0.30f * glassScrimStrength).coerceIn(0.22f, 0.58f))
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(200)),
            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backdropScrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (reducedMotion) fadeIn() else fadeIn(tween(220)) +
                slideInVertically(spring(dampingRatio = 0.68f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)) { -it / 2 } +
                scaleIn(initialScale = 0.86f),
            exit = if (reducedMotion) fadeOut() else fadeOut(tween(260)) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.Center)
                .executingTopSafePadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .widthIn(max = 360.dp)
        ) {
            when (edition) {
                AppEdition.MOCHI -> {
                    val mochiPalette = remember(colors.isDark, resolved.editionAccentId, resolved.accentIntensity) {
                        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
                            edition = AppEdition.MOCHI,
                            isDark = colors.isDark,
                            selectedId = resolved.editionAccentId,
                            accentIntensity = resolved.accentIntensity
                        )
                        buildMochiPalette(colors.isDark, accentOverride = accentOverride)
                    }
                    CompositionLocalProvider(LocalMochiColors provides mochiPalette) {
                        MochiClayCard(
                            cornerRadius = 30.dp,
                            padding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss
                            )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (fireMode) {
                                    MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                                } else {
                                    MochiClayTrophy3D(size = 104.dp, animate = !reducedMotion)
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mochiPalette.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mochiPalette.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (fireMode) Color(0xFFFF6B1A).copy(alpha = 0.14f) else mochiPalette.clayWell,
                                    border = BorderStroke(1.dp, if (fireMode) Color(0xFFFF7A18) else mochiPalette.divider),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MochiClayFlame3D(size = 18.dp, animate = !reducedMotion && streakCount > 0)
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = mochiPalette.inkPrimary
                                        )
                                    }
                                }
                                MochiClayButton(
                                    text = buttonLabel,
                                    onClick = onDismiss,
                                    height = 46.dp
                                )
                            }
                        }
                    }
                }

                AppEdition.VERTEX -> {
                    val vertexPalette = remember(
                        colors.isDark,
                        resolved.effectiveGlassIntensity,
                        resolved.editionAccentId,
                        resolved.accentIntensity
                    ) {
                        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
                            edition = AppEdition.VERTEX,
                            isDark = colors.isDark,
                            selectedId = resolved.editionAccentId,
                            accentIntensity = resolved.accentIntensity
                        )
                        vertexColorsFor(
                            isDark = colors.isDark,
                            glassIntensity = resolved.effectiveGlassIntensity,
                            accentOverride = accentOverride
                        )
                    }
                    CompositionLocalProvider(LocalVertexColors provides vertexPalette) {
                        VertexGlassCard(
                            highlighted = true,
                            onClick = onDismiss
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (fireMode) {
                                    MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                                } else {
                                    ThemedCelebrationTrophyCup(
                                        pedestalTop = vertexPalette.accent,
                                        pedestalBottom = vertexPalette.accentDeep,
                                        size = 104.dp,
                                        animate = !reducedMotion
                                    )
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = vertexPalette.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vertexPalette.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (fireMode) vertexPalette.flameSoft else vertexPalette.cardSoft,
                                    border = BorderStroke(
                                        1.dp,
                                        if (fireMode) vertexPalette.flameOrange else vertexPalette.cardBorder
                                    ),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MochiClayFlame3D(size = 18.dp, animate = !reducedMotion && streakCount > 0)
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = vertexPalette.inkPrimary
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (fireMode) vertexPalette.flameOrange else vertexPalette.accent)
                                        .clickable {
                                            haptics.buttonPress()
                                            onDismiss()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (fireMode) "KEEP BLAZING" else "CONTINUE",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (fireMode) Color.White else vertexPalette.onAccent
                                    )
                                }
                            }
                        }
                    }
                }

                AppEdition.NEON -> {
                    val neonPalette = remember(colors.isDark, resolved.editionAccentId, resolved.accentIntensity) {
                        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
                            edition = AppEdition.NEON,
                            isDark = colors.isDark,
                            selectedId = resolved.editionAccentId,
                            accentIntensity = resolved.accentIntensity
                        )
                        neonColorsFor(isDark = colors.isDark, accentOverride = accentOverride)
                    }
                    CompositionLocalProvider(LocalNeonColors provides neonPalette) {
                        NeonGlassCard(
                            chamfered = true,
                            borderBrush = Brush.linearGradient(
                                if (fireMode) {
                                    listOf(Color(0xFFFFD54F), neonPalette.flameOrange, neonPalette.magenta)
                                } else {
                                    listOf(neonPalette.cyan, neonPalette.violet, neonPalette.magenta)
                                }
                            ),
                            onClick = onDismiss
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (fireMode) {
                                    MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                                } else {
                                    ThemedCelebrationTrophyCup(
                                        pedestalTop = neonPalette.cyan,
                                        pedestalBottom = neonPalette.violet,
                                        size = 104.dp,
                                        animate = !reducedMotion
                                    )
                                }
                                Text(
                                    text = titleText,
                                    fontFamily = ExecutingFonts.ManropeFamily,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neonPalette.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neonPalette.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                val chipShape = CyberChamferShape(cutDp = 7.dp)
                                Row(
                                    modifier = Modifier
                                        .clip(chipShape)
                                        .background(neonPalette.cardSoft)
                                        .border(
                                            width = 1.dp,
                                            color = if (fireMode) neonPalette.flameOrange else neonPalette.cyan.copy(alpha = 0.55f),
                                            shape = chipShape
                                        )
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MochiClayFlame3D(size = 18.dp, animate = !reducedMotion && streakCount > 0)
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = neonPalette.inkPrimary
                                    )
                                }
                                NeonChamferButton(
                                    label = if (fireMode) "KEEP BLAZING" else "AWESOME",
                                    onClick = {
                                        haptics.buttonPress()
                                        onDismiss()
                                    },
                                    brush = if (fireMode) {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFFD54F), neonPalette.flameOrange, neonPalette.magenta)
                                        )
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }
                }

                AppEdition.LUMINA -> {
                    val luminaPalette = remember(colors.isDark, resolved.editionAccentId, resolved.accentIntensity) {
                        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
                            edition = AppEdition.LUMINA,
                            isDark = colors.isDark,
                            selectedId = resolved.editionAccentId,
                            accentIntensity = resolved.accentIntensity
                        )
                        buildLuminaPalette(darkMode = colors.isDark, accentOverride = accentOverride)
                    }
                    CompositionLocalProvider(LocalLuminaColors provides luminaPalette) {
                        val luminaFrostAlpha = if (resolved.liteMode || !resolved.glassEnabled) {
                            1f
                        } else {
                            (0.68f + 0.24f * resolved.effectiveTransparency.coerceIn(0.35f, 1f)).coerceIn(0.72f, 0.96f)
                        }
                        LuminaGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 28.dp,
                            borderColor = if (fireMode) luminaPalette.orange.copy(alpha = 0.65f) else luminaPalette.cardBorder,
                            onClick = onDismiss
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (!luminaPalette.isDark) {
                                            Color.White.copy(alpha = luminaFrostAlpha)
                                        } else {
                                            Color(0xFF16122B).copy(alpha = luminaFrostAlpha)
                                        }
                                    )
                                    .padding(horizontal = 24.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (fireMode) {
                                    MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                                } else {
                                    ThemedCelebrationTrophyCup(
                                        pedestalTop = luminaPalette.violet,
                                        pedestalBottom = luminaPalette.indigo,
                                        size = 104.dp,
                                        animate = !reducedMotion
                                    )
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = luminaPalette.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = luminaPalette.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (fireMode) luminaPalette.peachSoft else luminaPalette.violetSoft,
                                    border = BorderStroke(1.dp, if (fireMode) luminaPalette.orange else luminaPalette.divider),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MochiClayFlame3D(size = 18.dp, animate = !reducedMotion && streakCount > 0)
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = luminaPalette.inkPrimary
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                if (fireMode) {
                                                    listOf(Color(0xFFFF9E1B), Color(0xFFFF5A1F))
                                                } else {
                                                    listOf(luminaPalette.violet, luminaPalette.indigo)
                                                }
                                            )
                                        )
                                        .clickable {
                                            haptics.buttonPress()
                                            onDismiss()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = buttonLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                AppEdition.AURA -> {
                    val auraPalette = remember(colors.isDark, resolved.editionAccentId, resolved.accentIntensity) {
                        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
                            edition = AppEdition.AURA,
                            isDark = colors.isDark,
                            selectedId = resolved.editionAccentId,
                            accentIntensity = resolved.accentIntensity
                        )
                        buildAuraPalette(isDark = colors.isDark, accentOverride = accentOverride)
                    }
                    CompositionLocalProvider(LocalAuraColors provides auraPalette) {
                        AuraCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 28.dp,
                            onClick = onDismiss
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (fireMode) {
                                    MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                                } else {
                                    ThemedCelebrationTrophyCup(
                                        pedestalTop = auraPalette.accentMid,
                                        pedestalBottom = auraPalette.accentDeep,
                                        size = 104.dp,
                                        animate = !reducedMotion
                                    )
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = auraPalette.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = auraPalette.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (fireMode) auraPalette.peachBg else auraPalette.accentSoft,
                                    border = BorderStroke(
                                        1.dp,
                                        if (fireMode) auraPalette.peachInk else auraPalette.cardBorder
                                    ),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MochiClayFlame3D(size = 18.dp, animate = !reducedMotion && streakCount > 0)
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = auraPalette.inkPrimary
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                if (fireMode) {
                                                    listOf(Color(0xFFFF9E1B), Color(0xFFFF5A1F))
                                                } else {
                                                    listOf(auraPalette.accentMid, auraPalette.accentDeep)
                                                }
                                            )
                                        )
                                        .clickable {
                                            haptics.buttonPress()
                                            onDismiss()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = buttonLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                AppEdition.VANGUARD -> {
                    val vInk = if (colors.isDark) Color(0xFF3E5283) else Color(0xFF10182E)
                    val vBg = if (colors.isDark) Color(0xFF16203B) else Color(0xFFFFFCF6)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = vBg,
                        border = BorderStroke(2.2.dp, vInk),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (fireMode) {
                                MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                            } else {
                                ThemedCelebrationTrophyCup(
                                    pedestalTop = colors.accent,
                                    pedestalBottom = Color(0xFF1A2952),
                                    size = 104.dp,
                                    animate = !reducedMotion
                                )
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                ),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.accentSoft,
                                border = BorderStroke(1.5.dp, vInk)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.buttonPress()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.8.dp, vInk),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = buttonLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                    )
                                )
                            }
                        }
                    }
                }

                AppEdition.IRON_REALM -> {
                    val irBorder = if (colors.isDark) Color(0xFF6B552D) else Color(0xFF8C7245)
                    val irBg = if (colors.isDark) Color(0xFF151821) else Color(0xFFFAF4E6)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = irBg,
                        border = BorderStroke(1.6.dp, colors.accent),
                        shadowElevation = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (fireMode) {
                                MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                            } else {
                                ThemedCelebrationTrophyCup(
                                    pedestalTop = colors.accent,
                                    pedestalBottom = Color(0xFF2B200B),
                                    size = 104.dp,
                                    animate = !reducedMotion
                                )
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.accentSoft,
                                border = BorderStroke(1.dp, irBorder)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.buttonPress()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(buttonLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                AppEdition.CLASSIC -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (fireMode) Color(0xFFFF7A18) else colors.accent.copy(alpha = 0.45f)
                        ),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (fireMode) {
                                MochiClayFlame3D(size = 104.dp, animate = !reducedMotion)
                            } else {
                                ThemedCelebrationTrophyCup(
                                    pedestalTop = colors.accent,
                                    pedestalBottom = colors.accent.copy(alpha = 0.78f),
                                    size = 104.dp,
                                    animate = !reducedMotion
                                )
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (fireMode) Color(0xFFFF6B1A).copy(alpha = 0.14f) else colors.surfaceMuted,
                                border = BorderStroke(1.dp, if (fireMode) Color(0xFFFF7A18) else colors.border),
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MochiClayFlame3D(size = 18.dp, animate = !reducedMotion && streakCount > 0)
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (fireMode) Color(0xFFFF6B1A) else colors.accent)
                                    .clickable {
                                        haptics.buttonPress()
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = buttonLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (fireMode) Color.White else colors.onAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

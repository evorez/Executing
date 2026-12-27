package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Tracks whether the one-time cold launch reveal has already run in this process,
 * preventing replays across configuration changes, background/foreground cycles,
 * system pickers, screen navigation, or active focus session resumption.
 */
object ExecutingLaunchRevealGuard {
    @Volatile
    private var consumedForProcess: Boolean = false

    fun shouldShowForColdLaunch(
        settings: AppSettings,
        hasDeepLink: Boolean,
        reduceMotion: Boolean,
        liteMode: Boolean = settings.liteMode
    ): Boolean {
        if (consumedForProcess) return false
        if (!settings.onboardingCompleted) return false
        if (hasDeepLink) return false
        if (settings.activeFocusRunning || settings.activeFocusAccumulatedMs > 0L) return false
        if (reduceMotion || liteMode) return false
        return true
    }

    fun markConsumed() {
        consumedForProcess = true
    }

    internal fun resetForTest() {
        consumedForProcess = false
    }
}

/**
 * Lightweight, strictly non-blocking signature launch reveal using the official
 * Executing monogram and slogan: "Executing — Less intention. More execution."
 *
 * Does not intercept pointer input or consume the user's first tap, and disappears
 * naturally right after a brief concurrent reveal.
 */
@Composable
fun ExecutingLaunchRevealOverlay(
    settings: AppSettings,
    hasDeepLink: Boolean,
    modifier: Modifier = Modifier
) {
    val policy = ExecutingTheme.motionPolicy
    val resolved = ExecutingTheme.resolved
    val tokens = ExecutingTheme.motionTokens
    val colors = ExecutingTheme.colors

    var visible by remember {
        val show = ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
            settings = settings,
            hasDeepLink = hasDeepLink,
            reduceMotion = policy.isOff || policy.reducedMotionApplied,
            liteMode = resolved.liteMode
        )
        ExecutingLaunchRevealGuard.markConsumed()
        mutableStateOf(show)
    }

    if (!visible) return

    val ringSweep = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.90f) }
    val copyAlpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        val revealMs = (tokens.contentMs).coerceIn(180, 320)
        coroutineScope {
            launch {
                ringSweep.animateTo(1f, tween(durationMillis = revealMs, easing = tokens.easing))
            }
            launch {
                logoScale.animateTo(1f, ExecutingMotionTokens.pressSpring(policy))
            }
            launch {
                copyAlpha.animateTo(1f, tween(durationMillis = tokens.microMs.coerceIn(90, 180), easing = tokens.easing))
            }
        }
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(durationMillis = tokens.componentMs.coerceIn(120, 240), easing = tokens.easing)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.06f),
                            if (colors.isDark) Color(0xFF000000) else Color(0xFFF8FAFC)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val accentColor = colors.accent
                    val trackColor = colors.borderSubtle
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 2.5.dp.toPx()
                        val inset = strokePx + 2.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        drawArc(
                            color = trackColor.copy(alpha = 0.45f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * ringSweep.value,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .graphicsLayer {
                                scaleX = logoScale.value
                                scaleY = logoScale.value
                            }
                            .clip(CircleShape)
                            .background(Color(0xFF000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.executing_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = executingWordmark("EXECUTING"),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.4.sp
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.graphicsLayer { alpha = copyAlpha.value }
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(stringResource(R.string.brand_philosophy),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.graphicsLayer { alpha = copyAlpha.value }
                )
            }
        }
    }
}

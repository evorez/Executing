package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Immutable
fun MochiClayLogo3D(
    size: Dp = 104.dp,
    animateOnMount: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val reduced = ExecutingTheme.reduceMotion
    val scaleX = remember { Animatable(if (animateOnMount && !reduced) 0.78f else 1f) }
    val scaleY = remember { Animatable(if (animateOnMount && !reduced) 1.18f else 1f) }

    LaunchedEffect(animateOnMount, reduced) {
        if (animateOnMount && !reduced) {
            scaleX.animateTo(1.10f, spring(dampingRatio = 0.52f, stiffness = 420f))
            scaleX.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 360f))
        }
    }
    LaunchedEffect(animateOnMount, reduced) {
        if (animateOnMount && !reduced) {
            scaleY.animateTo(0.88f, spring(dampingRatio = 0.52f, stiffness = 420f))
            scaleY.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 360f))
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                this.scaleX = scaleX.value
                this.scaleY = scaleY.value
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Soft ambient purple floor shadow
        drawOval(
            color = palette.purpleBottom.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.16f, h * 0.84f),
            size = Size(w * 0.68f, h * 0.12f)
        )
        // Plump clay squircle badge
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFB59DFF), palette.purpleBottom, Color(0xFF5D3FD3)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.72f, h * 0.70f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        // Top glossy highlight
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0f))),
            topLeft = Offset(w * 0.20f, h * 0.20f),
            size = Size(w * 0.60f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // Embossed white checkmark
        val check = Path().apply {
            moveTo(w * 0.34f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // 3 playful clay splash ticks (top-right)
        listOf(
            Offset(w * 0.77f, h * 0.12f) to Offset(w * 0.83f, h * 0.04f),
            Offset(w * 0.86f, h * 0.19f) to Offset(w * 0.95f, h * 0.14f),
            Offset(w * 0.89f, h * 0.29f) to Offset(w * 0.96f, h * 0.29f)
        ).forEach { (p0, p1) ->
            drawLine(
                color = palette.purpleBottom.copy(alpha = 0.85f),
                start = p0,
                end = p1,
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 3D Clay Bullseye Target + Arrow (Consistency Hero Card).
 */
@Composable
fun MochiClayTarget3D(
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.mochi_fluent_bullseye_3d),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * 3D Clay Flame for streak milestones.
 */
@Composable
fun MochiClayFlame3D(
    size: Dp = 24.dp,
    animate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(enabled = animate)
    val pulse = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiFlame")
        inf.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flameScale"
        ).value
    } else 1f

    Image(
        painter = painterResource(id = R.drawable.mochi_fluent_fire_3d),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
    )
}

/**
 * 3D Golden Clay Trophy on Lavender Pedestal (Completion Celebrations & Achievements).
 */
@Composable
fun MochiClayTrophy3D(
    size: Dp = 112.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val reduced = ExecutingTheme.reduceMotion
    val bounce = remember { Animatable(if (animate && !reduced) 0.72f else 1f) }
    LaunchedEffect(animate, reduced) {
        if (animate && !reduced) {
            bounce.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 360f))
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
        // Lavender clay pedestal disc
        drawOval(
            brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
            topLeft = Offset(w * 0.20f, h * 0.78f),
            size = Size(w * 0.60f, h * 0.14f)
        )
        // Trophy handles
        val handleStroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        drawArc(
            color = Color(0xFFF5B731),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        drawArc(
            color = Color(0xFFF5B731),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.26f),
            size = Size(w * 0.24f, h * 0.28f),
            style = handleStroke
        )
        // Stem
        drawRoundRect(
            color = Color(0xFFE79F20),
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
                colors = listOf(Color(0xFFFFE57D), Color(0xFFF9B82C), Color(0xFFE69415)),
                start = Offset(w * 0.24f, h * 0.18f),
                end = Offset(w * 0.76f, h * 0.66f)
            )
        )
        // Embossed white checkmark on cup
        val check = Path().apply {
            moveTo(w * 0.39f, h * 0.40f)
            lineTo(w * 0.47f, h * 0.49f)
            lineTo(w * 0.63f, h * 0.31f)
        }
        drawPath(
            check,
            color = Color.White,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Playful 3D Clay Alarm Clock (Reminder interfaces).
 */
@Composable
fun MochiClayAlarmClock3D(
    size: Dp = 104.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(enabled = animate)
    val wobble = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiAlarmWobble")
        inf.animateFloat(
            initialValue = -4.5f,
            targetValue = 4.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wobbleDeg"
        ).value
    } else 0f

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = wobble }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Twin bells
        drawCircle(
            brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
            radius = w * 0.13f,
            center = Offset(w * 0.24f, h * 0.24f)
        )
        drawCircle(
            brush = Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)),
            radius = w * 0.13f,
            center = Offset(w * 0.76f, h * 0.24f)
        )
        // Feet
        drawLine(
            color = palette.purpleBottom,
            start = Offset(w * 0.32f, h * 0.76f),
            end = Offset(w * 0.24f, h * 0.90f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.purpleBottom,
            start = Offset(w * 0.68f, h * 0.76f),
            end = Offset(w * 0.76f, h * 0.90f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        // Outer lavender clay body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.purpleTop, palette.purpleBottom),
                center = Offset(w * 0.36f, h * 0.36f),
                radius = w * 0.55f
            ),
            radius = w * 0.34f,
            center = Offset(w * 0.50f, h * 0.54f)
        )
        // Pearl dial face
        drawCircle(
            color = Color(0xFFFBF9FF),
            radius = w * 0.24f,
            center = Offset(w * 0.50f, h * 0.54f)
        )
        // Hands
        drawLine(
            color = Color(0xFF3E2B85),
            start = Offset(w * 0.50f, h * 0.54f),
            end = Offset(w * 0.42f, h * 0.41f),
            strokeWidth = w * 0.05f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF3E2B85),
            start = Offset(w * 0.50f, h * 0.54f),
            end = Offset(w * 0.60f, h * 0.46f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
        // Splash ticks
        listOf(
            Offset(w * 0.83f, h * 0.14f) to Offset(w * 0.90f, h * 0.06f),
            Offset(w * 0.90f, h * 0.24f) to Offset(w * 0.98f, h * 0.19f)
        ).forEach { (p0, p1) ->
            drawLine(
                color = palette.purpleBottom.copy(alpha = 0.85f),
                start = p0,
                end = p1,
                strokeWidth = w * 0.04f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Floating 3D Clay Clipboard Illustration (Empty states).
 */
@Composable
fun MochiClayClipboard3D(
    size: Dp = 116.dp,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive()
    val floatY = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiClipboardFloat")
        inf.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "floatY"
        ).value
    } else 0f

    Image(
        painter = painterResource(id = R.drawable.mochi_fluent_clipboard_3d),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = floatY.dp.toPx() }
    )
}

/**
 * Three bouncing clay dots for loading / launch state.
 */
@Composable
fun MochiBouncingDots(
    modifier: Modifier = Modifier,
    dotSize: Dp = 8.dp
) {
    val palette = LocalMochiColors.current
    val shouldAnimate = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive()
    val phase = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "mochiDots")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dotsPhase"
        ).value
    } else 0f

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..2) {
            val offsetDp = if (!shouldAnimate) 0f else {
                val wave = sin(phase - i * 0.9f).coerceAtLeast(0f)
                -wave * 5f
            }
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .offset(y = offsetDp.dp)
                    .clip(CircleShape)
                    .background(
                        if (i == 0) palette.purpleBottom
                        else if (i == 1) palette.purpleTop
                        else palette.purpleTop.copy(alpha = 0.55f)
                    )
            )
        }
    }
}

/**
 * Weekly Activity 7-bar squishy 3D pill chart matching the Status screen in the reference.
 */
@Composable
fun MochiClayWeeklyChart(
    dayValues: List<Float>,
    dayLabels: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    chartHeight: Dp = 128.dp
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val resolvedDayLabels = remember(dayLabels, firstDayOfWeek) {
        if (dayLabels.isNotEmpty()) dayLabels
        else (0..6).map { offset ->
            firstDayOfWeek.plus(offset.toLong())
                .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
        }
    }
    val safeValues = remember(dayValues) {
        (0..6).map { idx -> dayValues.getOrElse(idx) { 0f }.coerceIn(0f, 1f) }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Y-axis ticks matching reference (100%, 75%, 50%, 25%, 0%)
        Column(
            modifier = Modifier.height(chartHeight).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            listOf("100%", "75%", "50%", "25%", "0%").forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.inkMuted
                )
            }
        }

        Row(
            modifier = Modifier.weight(1f).height(chartHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            safeValues.forEachIndexed { idx, value ->
                val animFraction by animateFloatAsState(
                    targetValue = value,
                    animationSpec = if (resolved.reducedMotion) tween(0) else spring(
                        dampingRatio = 0.72f,
                        stiffness = 260f
                    ),
                    label = "mochiBar$idx"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val isZero = value <= 0.01f
                        val barFrac = if (isZero) 0.08f else animFraction.coerceIn(0.14f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(barFrac)
                                .then(
                                    if (!isZero && !resolved.liteMode && resolved.shadowsEnabled) {
                                        Modifier.outwardGlassShadow(
                                            cornerRadius = 999.dp,
                                            elevation = 5.dp,
                                            shadowColor = palette.purpleBottom.copy(alpha = 0.28f)
                                        )
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isZero) {
                                        Brush.verticalGradient(
                                            listOf(
                                                palette.purpleBottom.copy(alpha = 0.22f),
                                                palette.purpleBottom.copy(alpha = 0.16f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                palette.purpleTop,
                                                palette.purpleBottom
                                            )
                                        )
                                    }
                                )
                                .then(
                                    if (!isZero && !resolved.liteMode) {
                                        Modifier.drawBehind {
                                            drawRoundRect(
                                                color = Color.White.copy(alpha = 0.28f),
                                                topLeft = Offset(size.width * 0.18f, size.height * 0.05f),
                                                size = Size(size.width * 0.22f, size.height * 0.88f),
                                                cornerRadius = CornerRadius(size.width / 2f, size.width / 2f)
                                            )
                                        }
                                    } else Modifier
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = resolvedDayLabels.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkSecondary
                    )
                }
            }
        }
    }
}

/**
 * 3D Clay Profile Avatar Frame with smooth scale+fade transition on photo change.
 */
@Composable
fun MochiClayAvatarFrame(
    profilePhotoPath: String,
    userName: String,
    size: Dp = 84.dp,
    showEditBadge: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    var bitmap by remember(profilePhotoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(profilePhotoPath) {
        bitmap = if (profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(profilePhotoPath) }
        } else null
    }
    val initials = remember(userName) {
        userName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "E" }
    }

    Box(
        modifier = modifier
            .size(size + 6.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (!resolved.liteMode && resolved.shadowsEnabled) {
                        Modifier.outwardGlassShadow(
                            cornerRadius = 999.dp,
                            elevation = 9.dp,
                            shadowColor = palette.purpleBottom.copy(alpha = 0.25f)
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.clayElevated, palette.claySoftLavender)
                    )
                )
                .border(3.dp, palette.clayHighlight.copy(alpha = if (palette.isDark) 0.24f else 0.95f), CircleShape)
                .padding(3.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = bitmap,
                transitionSpec = {
                    if (resolved.reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.72f))) togetherWith
                            (fadeOut(tween(180)) + scaleOut(targetScale = 0.92f))
                    }
                },
                label = "mochiAvatarTransition"
            ) { bmp ->
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.a11y_profile_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (size.value * 0.34f).sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom)))
                    .border(2.dp, palette.clayElevated, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.a11y_edit_profile_photo),
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Clean borderless 7-day clay pill strip matching the reference Habits screen (1576.png).
 */
@Composable
fun MochiClayWeekStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    dayCompletionRatio: (LocalDate) -> Float?,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(selectedDate, firstDayOfWeek) {
        selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }
    val days = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { day ->
            val selected = day == selectedDate
            val isToday = day == today
            val ratio = dayCompletionRatio(day)
            val shape = RoundedCornerShape(16.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (selected && !resolved.liteMode && resolved.shadowsEnabled) {
                            Modifier.outwardGlassShadow(
                                cornerRadius = 16.dp,
                                elevation = 9.dp,
                                shadowColor = palette.purpleBottom.copy(alpha = 0.36f)
                            )
                        } else Modifier
                    )
                    .clip(shape)
                    .background(
                        when {
                            selected -> Brush.verticalGradient(listOf(palette.purpleTop, palette.purpleBottom))
                            isToday -> Brush.verticalGradient(listOf(palette.clayElevated, palette.claySurface))
                            else -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .then(
                        if (isToday && !selected) {
                            Modifier.border(1.dp, palette.purpleTop.copy(alpha = 0.45f), shape)
                        } else if (selected && !resolved.liteMode) {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                        } else Modifier
                    )
                    .clickable {
                        haptics.calendarSelect()
                        onSelectDate(day)
                    }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    color = if (selected) Color.White.copy(alpha = 0.88f) else palette.inkMuted
                )
                Text(
                    text = day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    ),
                    color = if (selected) Color.White else palette.inkPrimary
                )
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                selected -> Color.White.copy(alpha = if (ratio != null) 0.9f else 0f)
                                ratio != null && ratio >= 1f -> palette.mint
                                ratio != null && ratio > 0f -> palette.purpleBottom
                                ratio != null -> palette.inkMuted.copy(alpha = 0.45f)
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

package `in`.evorez.executing.ui.screens.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import `in`.evorez.executing.domain.model.ReaderPageAnimation
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

/**
 * Physical book page transition surface supporting:
 * - PAPER_TURN: finger-following curvature, warm backside shading, cast shadow, velocity release,
 *   cancel/reverse mid-gesture, and automatic Reduced Motion / Lite Mode fallback.
 * - SLIDE, FADE, NONE
 * - Selection guard: disables swipe paging while text selection is active.
 */
@Composable
fun BookPageCurlCanvas(
    currentPageIndex: Int,
    pageCount: Int,
    animationMode: ReaderPageAnimation,
    directionRtl: Boolean,
    reduceMotion: Boolean,
    liteMode: Boolean,
    selectionActive: Boolean,
    theme: ResolvedReaderTheme,
    onPageChange: (Int) -> Unit,
    onCenterTap: () -> Unit,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    pageContent: @Composable (pageIndex: Int) -> Unit
) {
    val effectiveMode = remember(animationMode, reduceMotion, liteMode) {
        when {
            animationMode == ReaderPageAnimation.NONE -> ReaderPageAnimation.NONE
            reduceMotion || liteMode -> {
                if (animationMode == ReaderPageAnimation.PAPER_TURN || animationMode == ReaderPageAnimation.SLIDE) {
                    ReaderPageAnimation.FADE
                } else {
                    animationMode
                }
            }
            else -> animationMode
        }
    }

    val canGoNext = currentPageIndex < pageCount - 1
    val canGoPrev = currentPageIndex > 0

    // Tap navigation helper
    fun stepForward() {
        onUserInteraction()
        if (canGoNext) onPageChange(currentPageIndex + 1)
    }

    fun stepBackward() {
        onUserInteraction()
        if (canGoPrev) onPageChange(currentPageIndex - 1)
    }

    if (effectiveMode != ReaderPageAnimation.PAPER_TURN) {
        // SLIDE, FADE, or NONE with tap zones + optional swipe
        val scope = rememberCoroutineScope()
        var swipeAccum by remember(currentPageIndex) { mutableFloatStateOf(0f) }

        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(currentPageIndex, pageCount, directionRtl, selectionActive) {
                    detectTapGestures { offset ->
                        onUserInteraction()
                        if (selectionActive) {
                            onCenterTap()
                            return@detectTapGestures
                        }
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val rel = offset.x / w
                        when {
                            rel < 0.20f -> if (directionRtl) stepForward() else stepBackward()
                            rel > 0.80f -> if (directionRtl) stepBackward() else stepForward()
                            else -> onCenterTap()
                        }
                    }
                }
                .then(
                    if (!selectionActive) {
                        Modifier.pointerInput(currentPageIndex, pageCount, directionRtl) {
                            detectHorizontalDragGestures(
                                onDragStart = { swipeAccum = 0f },
                                onHorizontalDrag = { _, dragAmount -> swipeAccum += dragAmount },
                                onDragEnd = {
                                    onUserInteraction()
                                    val threshold = size.width * 0.14f
                                    if (abs(swipeAccum) > threshold) {
                                        val isForward = if (directionRtl) swipeAccum > 0f else swipeAccum < 0f
                                        if (isForward) stepForward() else stepBackward()
                                    }
                                    swipeAccum = 0f
                                },
                                onDragCancel = { swipeAccum = 0f }
                            )
                        }
                    } else Modifier
                )
        ) {
            AnimatedContent(
                targetState = currentPageIndex,
                transitionSpec = {
                    when (effectiveMode) {
                        ReaderPageAnimation.NONE -> fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        ReaderPageAnimation.FADE -> fadeIn(tween(190)) togetherWith fadeOut(tween(170))
                        else -> {
                            val forward = targetState > initialState
                            val sign = if (directionRtl) -1 else 1
                            val dir = (if (forward) 1 else -1) * sign
                            (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it * dir / 2 } +
                                fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it * dir / 3 } +
                                    fadeOut(tween(150)))
                        }
                    }
                },
                label = "ReaderPageTransition"
            ) { idx ->
                Box(modifier = Modifier.fillMaxSize().background(theme.pageBackground)) {
                    pageContent(idx.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                }
            }
        }
        return
    }

    // Authentic finger-following PAPER_TURN canvas
    val scope = rememberCoroutineScope()
    val curlAnim = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    // dragDirection: +1 = turning forward (next page), -1 = turning backward (prev page), 0 = idle
    var dragDirection by remember { mutableIntStateOf(0) }
    var dragTouchYFraction by remember { mutableFloatStateOf(0.55f) }

    fun animatePageTurn(forward: Boolean) {
        if (curlAnim.isRunning) return
        if (forward && !canGoNext) return
        if (!forward && !canGoPrev) return
        onUserInteraction()
        scope.launch {
            dragDirection = if (forward) 1 else -1
            dragTouchYFraction = 0.52f
            curlAnim.snapTo(0f)
            curlAnim.animateTo(1f, animationSpec = tween(290, easing = FastOutSlowInEasing))
            val nextIdx = if (forward) currentPageIndex + 1 else currentPageIndex - 1
            dragDirection = 0
            curlAnim.snapTo(0f)
            onPageChange(nextIdx)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(theme.pageBackground)
            .pointerInput(currentPageIndex, pageCount, directionRtl, selectionActive) {
                detectTapGestures { offset ->
                    onUserInteraction()
                    if (selectionActive) {
                        onCenterTap()
                        return@detectTapGestures
                    }
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val rel = offset.x / w
                    when {
                        rel < 0.20f -> if (directionRtl) animatePageTurn(true) else animatePageTurn(false)
                        rel > 0.80f -> if (directionRtl) animatePageTurn(false) else animatePageTurn(true)
                        else -> onCenterTap()
                    }
                }
            }
            .then(
                if (!selectionActive) {
                    Modifier.pointerInput(currentPageIndex, pageCount, directionRtl) {
                        var velocityTracker = VelocityTracker()
                        var totalDelta = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                onUserInteraction()
                                velocityTracker = VelocityTracker()
                                totalDelta = 0f
                                isDragging = true
                                dragDirection = 0
                                dragTouchYFraction = (startOffset.y / size.height.toFloat().coerceAtLeast(1f))
                                    .coerceIn(0.15f, 0.85f)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                totalDelta += dragAmount
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val logicalForwardDelta = if (directionRtl) totalDelta else -totalDelta

                                val desiredDir = when {
                                    logicalForwardDelta > 4f && canGoNext -> 1
                                    logicalForwardDelta < -4f && canGoPrev -> -1
                                    else -> 0
                                }
                                dragDirection = desiredDir
                                val progress = if (desiredDir == 0) {
                                    0f
                                } else {
                                    (abs(logicalForwardDelta) / (w * 0.82f)).coerceIn(0f, 1f)
                                }
                                dragTouchYFraction = (change.position.y / size.height.toFloat().coerceAtLeast(1f))
                                    .coerceIn(0.15f, 0.85f)
                                scope.launch { curlAnim.snapTo(progress) }
                            },
                            onDragEnd = {
                                isDragging = false
                                val velX = velocityTracker.calculateVelocity().x
                                val logicalVel = if (directionRtl) velX else -velX
                                val curProgress = curlAnim.value
                                val dir = dragDirection
                                val shouldComplete = when (dir) {
                                    1 -> curProgress >= 0.34f || logicalVel > 750f
                                    -1 -> curProgress >= 0.34f || logicalVel < -750f
                                    else -> false
                                }
                                scope.launch {
                                    if (shouldComplete && dir != 0) {
                                        curlAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                                        )
                                        val targetPage = if (dir > 0) currentPageIndex + 1 else currentPageIndex - 1
                                        dragDirection = 0
                                        curlAnim.snapTo(0f)
                                        onPageChange(targetPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                                    } else {
                                        curlAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                                        )
                                        dragDirection = 0
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                scope.launch {
                                    curlAnim.animateTo(0f, tween(180))
                                    dragDirection = 0
                                }
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        val progress = curlAnim.value
        val activeDir = dragDirection
        val underPageIndex = when {
            activeDir > 0 && canGoNext -> currentPageIndex + 1
            activeDir < 0 && canGoPrev -> currentPageIndex - 1
            else -> null
        }

        // 1. Underneath page (revealed as the current page lifts/curls away)
        if (underPageIndex != null && progress > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.pageBackground)
            ) {
                pageContent(underPageIndex)
            }
        }

        // 2. Active top page with live curl fold, shadow, and warm backside shading
        val isVisualRightToLeftFold = if (directionRtl) activeDir < 0 else activeDir > 0
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (activeDir != 0 && progress > 0.001f) {
                        val widthPx = size.width
                        val shift = widthPx * progress * 0.94f
                        translationX = if (isVisualRightToLeftFold) -shift else shift
                        // Slight book-spine rotation feel
                        rotationY = (if (isVisualRightToLeftFold) -1f else 1f) * (progress * 10f)
                        cameraDistance = 24f * density
                    }
                }
                .background(theme.pageBackground)
        ) {
            pageContent(currentPageIndex)
        }

        // 3. Procedural paper-curl fold highlight, backside strip, and cast shadow overlay
        if (activeDir != 0 && progress > 0.004f && progress < 0.996f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val foldX = if (isVisualRightToLeftFold) {
                    w * (1f - progress * 0.94f)
                } else {
                    w * (progress * 0.94f)
                }
                val curlBandW = (w * 0.12f * sin(progress * Math.PI).toFloat()).coerceIn(14f, w * 0.14f)
                val curveOffset = curlBandW * 0.35f * (0.5f + dragTouchYFraction * 0.5f)

                // Soft cast shadow onto the underneath page
                val shadowLeft = if (isVisualRightToLeftFold) foldX else (foldX - curlBandW * 1.4f).coerceAtLeast(0f)
                val shadowW = curlBandW * 1.45f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = if (isVisualRightToLeftFold) {
                            listOf(
                                Color.Black.copy(alpha = 0.24f * (1f - progress * 0.3f)),
                                Color.Black.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.24f * (1f - progress * 0.3f))
                            )
                        },
                        startX = shadowLeft,
                        endX = shadowLeft + shadowW
                    ),
                    topLeft = Offset(shadowLeft, 0f),
                    size = Size(shadowW, h)
                )

                // Curved lifted backside paper edge
                val curlPath = Path().apply {
                    if (isVisualRightToLeftFold) {
                        moveTo(foldX, 0f)
                        quadraticTo(foldX - curveOffset, h * dragTouchYFraction, foldX, h)
                        lineTo((foldX - curlBandW).coerceAtLeast(0f), h)
                        quadraticTo(
                            (foldX - curlBandW - curveOffset * 0.6f).coerceAtLeast(0f),
                            h * dragTouchYFraction,
                            (foldX - curlBandW).coerceAtLeast(0f),
                            0f
                        )
                    } else {
                        moveTo(foldX, 0f)
                        quadraticTo(foldX + curveOffset, h * dragTouchYFraction, foldX, h)
                        lineTo((foldX + curlBandW).coerceAtMost(w), h)
                        quadraticTo(
                            (foldX + curlBandW + curveOffset * 0.6f).coerceAtMost(w),
                            h * dragTouchYFraction,
                            (foldX + curlBandW).coerceAtMost(w),
                            0f
                        )
                    }
                    close()
                }
                drawPath(
                    path = curlPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            theme.pageBackside,
                            theme.pageBackground.copy(alpha = 0.96f),
                            theme.pageBackside
                        ),
                        startX = (foldX - curlBandW).coerceAtLeast(0f),
                        endX = (foldX + curlBandW).coerceAtMost(w)
                    )
                )

                // Subtle fold crease highlight line
                drawLine(
                    color = if (theme.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f),
                    start = Offset(foldX, 0f),
                    end = Offset(foldX, h),
                    strokeWidth = 1.6f
                )
            }
        }
    }
}

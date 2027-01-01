package `in`.evorez.executing.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The surface treatment an edition gives the shared floating navigation bar.
 *
 * The engine owns geometry, motion, drag, settle and accessibility — identical for every eligible
 * edition. An edition supplies only its own look: the tint laid over the host's live backdrop,
 * the resting pill ink, and the colours of the travelling lens.
 */
@Immutable
data class FloatingNavSurface(
    /** Tint laid over the host's live backdrop blur. Alpha is how strong the tint is. */
    val glassTint: Color,
    /** Ink of the selected pill at rest. */
    val lensFill: Color,
    /** Top-lit highlight inside the lens. */
    val lensHighlight: Color,
    /** Thin reflective perimeter. */
    val lensRim: Color,
    /** Soft local illumination centred on the active tab. */
    val lensGlow: Color,
    /** Colour of the selected icon and label. */
    val activeInk: Color,
    /** Colour of the resting icon and label. */
    val inactiveInk: Color,
    /** Fill of the resting tab in the reduced-effects path. */
    val flatFill: Color,
    /** Ring of the resting tab in the reduced-effects path. */
    val flatRing: Color,
    /** Height of the resting capsule. */
    val barHeight: Dp = 64.dp,
    /** Weight the selected tab gets when labels are shown, so a long name fits. */
    val selectedWeight: Float = 1f,
    /** Whether the selected label is uppercased in this edition's voice. */
    val uppercaseSelectedLabel: Boolean = false,
    /** Letter spacing added to the label, in sp. */
    val labelTracking: Float = 0f,
    /**
     * Whether the travelling lens lifts clear of the bar the way BitChord's glass navbar does
     * ([GlassSelectionPill]): it grows past the bar's height at the peak of a move, carries a
     * contact shadow and a bright rim only while it is off the bar, and lands flat again.
     */
    val lensLifts: Boolean = false,
    /** Height the lens grows past the bar at full lift, in dp (BitChord's PILL_GROW_HEIGHT). */
    val lensLiftDp: Dp = 9.dp,
    /** Contact shadow cast on the bar while the lens is lifted. */
    val lensLiftShadow: Color = Color.Black.copy(alpha = 0.30f),
    /** Bright rim the lifted lens carries (BitChord's inner highlight). */
    val lensLiftRim: Color = Color.White.copy(alpha = 0.55f),
    /** Ink opacity an unselected tab rests at (BitChord's glassContentColor is 0.65). */
    val inactiveInkAlpha: Float = 1f
)

private const val BarHorizontalPaddingDp = 6f
private const val TabLabelGapDp = 3f
private const val TabTouchInsetDp = 4f
private const val LensExpansionMs = 90
private const val LensContractMs = 150
private const val LensFadeMs = 140

/**
 * One floating liquid-glass navigation bar for CLASSIC, VERTEX, NEON and AURA.
 *
 * This is the single implementation all four eligible editions mount — they differ only in the
 * [FloatingNavSurface] they pass, so geometry, drag, settle and accessibility are literally the
 * same code on every one of them. The two protected editions never reach this composable: their
 * own files keep calling the untouched shared engine.
 *
 * What it reproduces from the reference (MeeTube @ `5d6e4c2b341…`; see [NavLensPhysics]):
 *
 *  - the selected pill lifts into a **lens wider and taller than its tab**, glides to the picked
 *    tab on a spring with a slight overshoot, **stretches with its real speed**, and settles back
 *    into the resting pill;
 *  - the **whole bar leans** towards the picked tab and wobbles once (wider-then-taller);
 *  - a **finger dragged along the bar** carries the lens 1:1, pops the bar outward, and on release
 *    hands the lens to the nearest tab on a spring that inherits the flick's velocity;
 *  - everything the lens draws is read in the **draw phase**, so a drag frame neither
 *    recomposes nor allocates.
 *
 * Glass: this draws inside the floating pill host that already owns the real backdrop blur, so it
 * never blurs a second time. With glass on the lens is clear and lets the host's backdrop show
 * through it; with glass off ([flatLens]) it becomes a flat tinted capsule carrying the same
 * information.
 */
@Composable
fun FloatingGlassNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    surface: FloatingNavSurface,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    labelFontSize: TextUnit = 11.5.sp,
    showNavLabels: Boolean = ExecutingTheme.settings.showNavLabels,
    tabDescriptions: List<String> = emptyList(),
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    if (items.isEmpty()) return

    val resolved = ExecutingTheme.resolved
    val reduceMotion = resolved.reducedMotion
    val flatLens = resolved.liteMode || !resolved.glassEnabled

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val clampedSelected = selectedIndex.coerceIn(0, items.lastIndex)
    val settledPosition = remember { Animatable(clampedSelected.toFloat()) }
    val lensGrowth: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) }
    val lensPresence: Animatable<Float, AnimationVector1D> = remember { Animatable(1f) }
    val releaseStretch: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) }
    val releaseBend: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) }
    val barLean: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) }
    val barPop: Animatable<Float, AnimationVector1D> = remember { Animatable(1f) }
    val gesture = remember { FloatingNavGesture(clampedSelected.toFloat()) }


    // Settle the lens on the real selection: this is the alignment guarantee. Whatever the
    // gesture did, the lens always ends on the tab the navigation state actually holds.
    LaunchedEffect(clampedSelected, reduceMotion) {
        if (gesture.isDragging) return@LaunchedEffect
        if (reduceMotion) {
            settledPosition.snapTo(clampedSelected.toFloat())
        } else {
            settledPosition.animateTo(
                targetValue = clampedSelected.toFloat(),
                animationSpec = spring(
                    dampingRatio = NavLensPhysics.GlideDamping,
                    stiffness = NavLensPhysics.GlideStiffness
                )
            )
        }
    }

    // The swell-into-lens and settle-back-into-pill cycle on every selection change.
    LaunchedEffect(clampedSelected) {
        if (reduceMotion || flatLens || gesture.isDragging) return@LaunchedEffect
        scope.launch { lensGrowth.animateTo(1f, tween(LensExpansionMs)) }
        scope.launch {
            lensPresence.animateTo(0f, tween(NavLensPhysics.SettleMs))
            lensPresence.snapTo(1f)
        }
    }

    // The bar leans toward the picked tab and wobbles once.
    LaunchedEffect(clampedSelected) {
        if (reduceMotion || flatLens) return@LaunchedEffect
        barLean.snapTo(0f)
        barLean.animateTo(1f, tween(NavLensPhysics.JiggleMs))
        barLean.snapTo(0f)
    }

    // A drag pops the bar outward while a finger is on it.
    LaunchedEffect(gesture.isDragging) {
        if (reduceMotion) {
            barPop.snapTo(1f)
            return@LaunchedEffect
        }
        barPop.animateTo(
            targetValue = NavLensPhysics.barDragScale(gesture.isDragging),
            animationSpec = spring(
                dampingRatio = if (gesture.isDragging) 0.38f else 0.62f,
                stiffness = if (gesture.isDragging) 420f else Spring.StiffnessMedium
            )
        )
    }

    // Read straight off the holder while a finger owns the lens, so a drag frame never
    // recomposes and never fights the settle animation.
    val positionProvider: () -> Float = {
        if (gesture.isDragging) gesture.dragPosition.floatValue else settledPosition.value
    }
    val growthProvider: () -> Float = { lensGrowth.value }
    val presenceProvider: () -> Float = {
        if (flatLens || reduceMotion || surface.lensLifts) 1f else lensPresence.value
    }
    val stretchProvider: () -> Float = {
        if (flatLens || reduceMotion) 0f
        else if (gesture.isDragging) gesture.dragStretch.floatValue
        else releaseStretch.value
    }
    val bendProvider: () -> Float = {
        if (flatLens || reduceMotion) 0f
        else if (gesture.isDragging) gesture.dragBend.floatValue
        else releaseBend.value
    }

    // Built once per surface: a drag frame allocates nothing here.
    val lensFillBrush = remember(surface) {
        Brush.verticalGradient(
            listOf(
                surface.lensHighlight,
                surface.lensFill.copy(alpha = surface.lensFill.alpha * 0.72f),
                surface.lensFill.copy(alpha = surface.lensFill.alpha * 0.40f)
            )
        )
    }
    val lensRimBrush = remember(surface) {
        Brush.verticalGradient(
            listOf(
                surface.lensRim.copy(alpha = 0.92f),
                surface.lensRim.copy(alpha = 0.46f),
                surface.lensRim.copy(alpha = 0.26f)
            )
        )
    }
    val glowBrush = remember(surface) {
        Brush.radialGradient(
            colors = listOf(
                surface.lensGlow,
                surface.lensGlow.copy(alpha = 0f)
            )
        )
    }

    val innerPadPx = with(density) { BarHorizontalPaddingDp.dp.toPx() }
    val touchPadPx = with(density) { TabTouchInsetDp.dp.toPx() }
    val leanPx = with(density) { NavLensPhysics.JiggleLeanDp.dp.toPx() }
    val rimStroke = remember(density) {
        Stroke(width = with(density) { 1.dp.toPx() }, cap = StrokeCap.Round)
    }
    val flatRingStroke = remember(density) {
        Stroke(width = with(density) { 1.dp.toPx() }, cap = StrokeCap.Round)
    }
    val skewMatrix = remember { Matrix() }
    val contactBandPx = with(density) { 6.dp.toPx() }
    val liftRimStroke = remember(density) {
        Stroke(width = with(density) { 0.5.dp.toPx() }, cap = StrokeCap.Round)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val lean = if (reduceMotion || flatLens) 0f else barLean.value
                val wobble = NavLensPhysics.jiggleWobble(lean)
                scaleX = barPop.value * (1f + 0.028f * wobble)
                scaleY = barPop.value * (1f - 0.04f * wobble)
                translationX = leanPx * lean
            }
            .pointerInput(items.size) {
                val usableW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                val tabWidthPx = usableW / items.size

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onInteractionChanged(true)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    val downTab = tabIndexAt(down.position.x, innerPadPx, tabWidthPx, items.size)
                    if (!reduceMotion && !flatLens) {
                        scope.launch { lensGrowth.animateTo(1f, tween(LensExpansionMs)) }
                    }

                    var totalDx = 0f
                    var dragged = false
                    var canceled = false
                    var localPos = settledPosition.value
                    var smoothedStretch = 0f
                    var smoothedBend = 0f

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            break
                        }
                        if (change.isConsumed) {
                            canceled = true
                            break
                        }
                        val delta = change.positionChange()
                        totalDx += delta.x
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        if (!dragged && abs(totalDx) > touchSlop) {
                            dragged = true
                            gesture.isDragging = true
                            localPos = settledPosition.value
                            if (!reduceMotion && !flatLens) {
                                scope.launch { lensGrowth.animateTo(1f, tween(LensExpansionMs)) }
                            }
                        }

                        if (dragged) {
                            change.consume()
                            localPos = NavPhysics.applyDragDelta(
                                currentPosition = localPos,
                                deltaPx = delta.x,
                                tabWidthPx = tabWidthPx,
                                tabCount = items.size
                            )
                            val targetStretch = if (reduceMotion || flatLens) {
                                0f
                            } else {
                                (abs(delta.x) / 15f).coerceIn(0f, 0.22f)
                            }
                            val targetBend = if (reduceMotion || flatLens) {
                                0f
                            } else {
                                (delta.x / 16f).coerceIn(-0.22f, 0.22f)
                            }
                            smoothedStretch = NavLensPhysics.smoothDrag(smoothedStretch, targetStretch, 0.40f)
                            smoothedBend = NavLensPhysics.smoothDrag(smoothedBend, targetBend, 0.42f)
                            gesture.dragPosition.floatValue = localPos
                            gesture.dragStretch.floatValue = smoothedStretch
                            gesture.dragBend.floatValue = smoothedBend
                        }
                    }

                    val velocity = velocityTracker.calculateVelocity().x

                    if (canceled) {
                        scope.launch {
                            gesture.isDragging = false
                            onInteractionChanged(false)
                            launch { lensGrowth.animateTo(0f, tween(LensContractMs)) }
                            launch { releaseStretch.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = 350f)) }
                            launch { releaseBend.animateTo(0f, spring(dampingRatio = 0.54f, stiffness = 360f)) }
                            if (reduceMotion) {
                                settledPosition.snapTo(clampedSelected.toFloat())
                            } else {
                                settledPosition.animateTo(
                                    clampedSelected.toFloat(),
                                    spring(
                                        dampingRatio = NavLensPhysics.GlideDamping,
                                        stiffness = NavLensPhysics.GlideStiffness
                                    )
                                )
                            }
                        }
                    } else if (dragged) {
                        val targetIdx = NavPhysics.resolveReleaseTargetTab(
                            currentPosition = localPos,
                            velocityPxPerSec = velocity,
                            tabWidthPx = tabWidthPx,
                            tabCount = items.size
                        )
                        if (targetIdx != clampedSelected) {
                            onSelectIndex(targetIdx)
                        }
                        scope.launch {
                            gesture.isDragging = false
                            onInteractionChanged(false)
                            launch { lensGrowth.animateTo(0f, tween(LensContractMs + 20)) }
                            launch {
                                if (reduceMotion) releaseStretch.snapTo(0f)
                                else releaseStretch.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = 350f))
                            }
                            launch {
                                if (reduceMotion) releaseBend.snapTo(0f)
                                else releaseBend.animateTo(0f, spring(dampingRatio = 0.54f, stiffness = 360f))
                            }
                            if (reduceMotion) {
                                settledPosition.snapTo(targetIdx.toFloat())
                            } else {
                                settledPosition.animateTo(
                                    targetValue = targetIdx.toFloat(),
                                    initialVelocity = (velocity / tabWidthPx).coerceIn(-9f, 9f),
                                    animationSpec = spring(
                                        dampingRatio = NavLensPhysics.GlideDamping,
                                        stiffness = NavLensPhysics.GlideStiffness
                                    )
                                )
                            }
                        }
                    } else {
                        gesture.isDragging = false
                        onInteractionChanged(false)
                        scope.launch {
                            lensGrowth.animateTo(0f, tween(LensFadeMs))
                            releaseStretch.snapTo(0f)
                            releaseBend.snapTo(0f)
                        }
                        if (downTab != clampedSelected) {
                            onSelectIndex(downTab)
                        }
                    }
                }
            }
            .drawBehind {
                val totalW = size.width
                val totalH = size.height
                val usableW = (totalW - innerPadPx * 2f).coerceAtLeast(1f)
                val tabWidthPx = usableW / items.size
                val pos = positionProvider()
                val growth = growthProvider()
                val presence = presenceProvider()
                val stretch = stretchProvider()
                val bend = bendProvider()

                // The lit pill swells past its tab as it travels: wider and taller by GROW_W/H,
                // and wider/flatter again in proportion to its speed along the spring.
                val lifts = surface.lensLifts && !flatLens && !reduceMotion
                val liftPx = surface.lensLiftDp.toPx()
                val growW = if (lifts) liftPx * 0.6f * growth else NavLensPhysics.GrowWidthDp.dp.toPx() * growth
                val growH = if (lifts) liftPx * growth else NavLensPhysics.GrowHeightDp.dp.toPx() * growth
                val restW = tabWidthPx - touchPadPx * 2f
                val restH = totalH - touchPadPx * 2f
                val stretchW = NavLensPhysics.reachFactor((pos - clampedSelected) * tabWidthPx, tabWidthPx)
                val speed = (stretch + (growth * 0.35f * stretchW)).coerceIn(0f, 1f)
                // BitChord's pill stretches 16% along its travel and squashes half of that in
                // height; the shared lens keeps its own 26% / one-third pair.
                val liftStretch = if (lifts) 0.16f else NavLensPhysics.Stretch
                val liftSquash = if (lifts) liftStretch * 0.5f else NavLensPhysics.Stretch / 3f
                val lensW = ((restW + growW) * (1f + liftStretch * speed))
                    .coerceAtMost(totalW)
                val lensH = ((restH + growH) * (1f - liftSquash * speed))
                    .coerceAtLeast(24f)
                val centreX = innerPadPx + tabWidthPx * (pos + 0.5f)
                val centreY = totalH * 0.5f
                val left = (centreX - lensW * 0.5f).coerceIn(innerPadPx, (totalW - innerPadPx - lensW).coerceAtLeast(innerPadPx))
                // The pill is drawn inside the glass view, which clips to the capsule, so the
                // lift can never extend past the bar's own height: it rises to fill it and leaves
                // the contact seam under its bottom edge.
                val top = if (lifts) {
                    (centreY - lensH * 0.5f).coerceIn(0f, (totalH - lensH).coerceAtLeast(0f))
                } else {
                    (centreY - lensH * 0.5f).coerceAtLeast(0f)
                }
                val radius = lensH * 0.5f
                val corner = CornerRadius(radius, radius)
                val lensTopLeft = Offset(left, top)
                val lensSize = Size(lensW, lensH)

                if (!flatLens && presence > 0.01f) {
                    drawCircle(
                        brush = glowBrush,
                        radius = lensW * 0.85f,
                        center = Offset(centreX, centreY),
                        alpha = (0.30f + 0.50f * growth).coerceIn(0f, 1f) * presence
                    )
                }

                val skewX = if (reduceMotion) 0f else (-bend * 0.45f).coerceIn(-0.11f, 0.11f)
                val lens: () -> Unit = {
                    if (flatLens) {
                        drawRoundRect(
                            color = surface.flatFill,
                            topLeft = lensTopLeft,
                            size = lensSize,
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = surface.flatRing,
                            topLeft = lensTopLeft,
                            size = lensSize,
                            cornerRadius = corner,
                            style = flatRingStroke
                        )
                    } else {
                        drawRoundRect(
                            brush = lensFillBrush,
                            topLeft = lensTopLeft,
                            size = lensSize,
                            cornerRadius = corner,
                            alpha = presence
                        )
                        drawRoundRect(
                            brush = lensRimBrush,
                            topLeft = lensTopLeft,
                            size = lensSize,
                            cornerRadius = corner,
                            style = rimStroke,
                            alpha = presence
                        )
                    }
                }

                if (abs(skewX) > 0.002f) {
                    skewMatrix.reset()
                    skewMatrix.values[Matrix.SkewX] = skewX
                    skewMatrix.values[Matrix.TranslateX] = -skewX * centreY
                    withTransform({ transform(skewMatrix) }) { lens() }
                } else {
                    lens()
                }

                // BitChord's lifted pill carries a contact shadow and a bright rim; both are shed
                // as it lands (they ride the same growth value the lift springs drive).
                if (lifts && growth > 0.01f) {
                    val g = growth.coerceIn(0f, 1f)
                    val band = contactBandPx * g
                    if (band > 0.5f) {
                        val clip = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    left = left,
                                    top = top,
                                    right = left + lensW,
                                    bottom = top + lensH,
                                    radiusX = radius,
                                    radiusY = radius
                                )
                            )
                        }
                        val save = drawContext.canvas.save()
                        drawContext.canvas.clipPath(clip)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    surface.lensLiftShadow.copy(alpha = 0f),
                                    surface.lensLiftShadow
                                ),
                                startY = top + lensH - band,
                                endY = top + lensH
                            ),
                            topLeft = Offset(left, top + lensH - band),
                            size = Size(lensW, band),
                            alpha = g
                        )
                        drawContext.canvas.restoreToCount(save)
                    }
                    drawRoundRect(
                        color = surface.lensLiftRim,
                        topLeft = lensTopLeft,
                        size = lensSize,
                        cornerRadius = corner,
                        style = liftRimStroke,
                        alpha = g
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = BarHorizontalPaddingDp.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == clampedSelected
                val description = tabDescriptions.getOrNull(index) ?: item.label
                Box(
                    modifier = Modifier
                        .let { base ->
                            if (isSelected && surface.selectedWeight > 1f && showNavLabels) {
                                base.weight(surface.selectedWeight)
                            } else {
                                base.weight(1f)
                            }
                        }
                        .fillMaxHeight()
                        .clickable(
                            role = Role.Tab,
                            onClick = { if (!isSelected) onSelectIndex(index) }
                        )
                        .semantics {
                            selected = isSelected
                            contentDescription = description
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Inactive layer: crisp, crossfades out as the lens arrives.
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.graphicsLayer {
                            val proximity = if (isSelected) 0f else 1f
                            alpha = proximity
                        }
                    ) {
                        Icon(
                            imageVector = item.unselectedIcon,
                            contentDescription = null,
                            tint = surface.inactiveInk.copy(alpha = surface.inactiveInkAlpha),
                            modifier = Modifier.size(iconSize)
                        )
                        if (showNavLabels) {
                            Spacer(Modifier.size(TabLabelGapDp.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = labelFontSize,
                                    letterSpacing = surface.labelTracking.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = surface.inactiveInk.copy(alpha = surface.inactiveInkAlpha),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Active layer: drawn in the edition's active ink, gently magnified.
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clearAndSetSemantics { }
                            .graphicsLayer {
                                val proximity = NavPhysics.tabProximityWeight(index, positionProvider())
                                alpha = proximity.coerceIn(0f, 1f)
                                val magnification = if (reduceMotion || flatLens) {
                                    1f
                                } else {
                                    1f + 0.06f * proximity
                                }
                                scaleX = magnification
                                scaleY = magnification
                            }
                    ) {
                        Icon(
                            imageVector = item.selectedIcon,
                            contentDescription = null,
                            tint = surface.activeInk,
                            modifier = Modifier.size(iconSize)
                        )
                        if (showNavLabels) {
                            Spacer(Modifier.size(TabLabelGapDp.dp))
                            Text(
                                text = if (surface.uppercaseSelectedLabel) item.label.uppercase() else item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = labelFontSize,
                                    letterSpacing = surface.labelTracking.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = surface.activeInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mutable drag state held outside the snapshot system: the pointer loop writes it and the draw
 * phase reads it, so a drag frame costs one float write and one draw — no recomposition.
 */
private class FloatingNavGesture(initialPos: Float) {
    var isDragging: Boolean = false
    val dragPosition = androidx.compose.runtime.mutableFloatStateOf(initialPos)
    val dragStretch = androidx.compose.runtime.mutableFloatStateOf(0f)
    val dragBend = androidx.compose.runtime.mutableFloatStateOf(0f)
}

private fun tabIndexAt(x: Float, innerPadPx: Float, tabWidthPx: Float, count: Int): Int =
    (((x - innerPadPx) / tabWidthPx).toInt()).coerceIn(0, count - 1)

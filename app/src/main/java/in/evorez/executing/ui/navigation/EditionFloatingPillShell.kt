package `in`.evorez.executing.ui.navigation

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.LocalExecutingSafeInsets
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Single centralized positioning configuration for ALL floating bottom navbars
 * across Basic Appearance and ALL 8 Special Editions.
 *
 * Baseline gap above Android's navigation bar inset was 10.dp. On a 1080x2400 reference display
 * (~2.625-3.0 density, median 2.75), shifting 60px upwards replaces the prior 30px shift with
 * +22.dp -> 32.dp total above [WindowInsets.navigationBars] (never stacked).
 */
object EditionNavbarLayout {
    val BaseBottomMarginDp: Dp = 10.dp
    val UpwardShiftDp: Dp = 22.dp
    val PillBottomMarginDp: Dp = BaseBottomMarginDp + UpwardShiftDp // 32.dp (~60px above 10.dp baseline)
    val HorizontalMarginDp: Dp = 18.dp
    val MaxWidthDp: Dp = 500.dp
    val ContentClearanceAbovePillDp: Dp = 30.dp
    val FabClearanceAbovePillDp: Dp = 12.dp

    fun pillHeightDp(showNavLabels: Boolean): Float = if (showNavLabels) 64f else 54f

    /**
     * BitChord's glass navbar capsule is 62dp when it carries labels — the height its
     * `GlassNavBar` uses. Only CLASSIC wears that navbar; every other edition keeps the
     * 64dp/54dp capsule above, so nothing outside CLASSIC moves.
     */
    fun pillHeightDp(showNavLabels: Boolean, edition: AppEdition): Float = when {
        edition == AppEdition.CLASSIC && showNavLabels -> 62f
        else -> pillHeightDp(showNavLabels)
    }

    fun pillBottomMarginPx(navBarBottomInsetPx: Int, density: Float): Int =
        navBarBottomInsetPx + (PillBottomMarginDp.value * density).roundToInt()

    fun bottomClearanceDp(
        navBarBottomInsetDp: Dp,
        showNavLabels: Boolean,
        pillVisible: Boolean,
        showNavBar: Boolean,
        hasFab: Boolean,
        edition: AppEdition = AppEdition.CLASSIC
    ): Dp {
        val navHeightDp = pillHeightDp(showNavLabels, edition).dp
        val fabExtra = if (hasFab && showNavBar) 66.dp else 0.dp
        return if (pillVisible) {
            navBarBottomInsetDp + PillBottomMarginDp + navHeightDp + ContentClearanceAbovePillDp + fabExtra
        } else {
            navBarBottomInsetDp + 16.dp + (if (hasFab && showNavBar) 66.dp else 8.dp)
        }
    }

    fun fabBottomMarginPx(
        navBarBottomInsetPx: Int,
        showNavLabels: Boolean,
        pillVisible: Boolean,
        density: Float,
        edition: AppEdition = AppEdition.CLASSIC
    ): Int {
        val navHeightPx = (pillHeightDp(showNavLabels, edition) * density).roundToInt()
        val gapPx = (FabClearanceAbovePillDp.value * density).roundToInt()
        return if (pillVisible) {
            pillBottomMarginPx(navBarBottomInsetPx, density) + navHeightPx + gapPx
        } else {
            navBarBottomInsetPx + ((BaseBottomMarginDp.value + FabClearanceAbovePillDp.value) * density).roundToInt()
        }
    }

    fun hideOffsetPx(
        navBarBottomInsetPx: Int,
        showNavLabels: Boolean,
        density: Float,
        edition: AppEdition = AppEdition.CLASSIC
    ): Float = (PillBottomMarginDp.value + pillHeightDp(showNavLabels, edition) + 38f) * density + navBarBottomInsetPx
}

/**
 * Authoritative floating pill navigation host shared across ALL Special Editions.
 * Centralizes raised pill positioning, system gesture clearance, Liquid Glass rendering,
 * scroll auto-hide physics, FAB placement, and Lite Mode bypass.
 */
@Composable
fun EditionFloatingPillShell(
    showNavBar: Boolean,
    litePillBackgroundColor: Color,
    litePillBorderColor: Color,
    glassTintColor: Color = Color.Transparent,
    resetKey: Any? = Unit,
    floatingActionContent: (@Composable () -> Unit)? = null,
    navBarContent: @Composable (onInteractionChanged: (Boolean) -> Unit) -> Unit,
    screenContent: @Composable (bottomClearance: Dp) -> Unit
) {
    val settings = ExecutingTheme.settings
    val resolved = ExecutingTheme.resolved
    val themeColors = ExecutingTheme.colors
    val reduceMotion = resolved.reducedMotion
    val parentComposition = rememberCompositionContext()
    val composeDensity = LocalDensity.current
    val providedSafeBottomPx = with(composeDensity) { LocalExecutingSafeInsets.current.bottom.roundToPx() }
    val providedSafeEndPx = with(composeDensity) { LocalExecutingSafeInsets.current.end.roundToPx() }
    val localNavBottomPx = WindowInsets.navigationBars.getBottom(composeDensity)
    val navBarBottomInsetPx = maxOf(providedSafeBottomPx, localNavBottomPx)
    val navBarBottomInsetDp = with(composeDensity) { navBarBottomInsetPx.toDp() }
    val hasFab = floatingActionContent != null

    var isNavVisible by remember { mutableStateOf(true) }
    var isNavInteracting by remember { mutableStateOf(false) }
    val scrollAccum = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(resetKey, settings.autoHideNavOnScroll, showNavBar) {
        isNavVisible = true
        scrollAccum.floatValue = 0f
    }

    // P3: hide the pill while the keyboard (IME) is up — no inset jank, no floating pill on top
    // of the keyboard.
    val imeVisible = LocalExecutingSafeInsets.current.imeBottom > 8.dp
    val effectiveVisible = showNavBar && !imeVisible && (isNavVisible || !settings.autoHideNavOnScroll)
    val bottomClearance = EditionNavbarLayout.bottomClearanceDp(
        navBarBottomInsetDp = navBarBottomInsetDp,
        showNavLabels = settings.showNavLabels,
        pillVisible = effectiveVisible,
        showNavBar = showNavBar,
        hasFab = hasFab,
        edition = settings.appEdition
    )

    val hideThresholdPx = with(composeDensity) { 42.dp.toPx() }
    val showThresholdPx = with(composeDensity) { 24.dp.toPx() }

    val showNavBarState = rememberUpdatedState(showNavBar)
    val autoHideState = rememberUpdatedState(settings.autoHideNavOnScroll)
    val isNavInteractingState = rememberUpdatedState(isNavInteracting)

    val navScrollConnection = remember(hideThresholdPx, showThresholdPx) {
        object : NestedScrollConnection {
            private fun handleVerticalDelta(dy: Float, dx: Float) {
                if (!autoHideState.value || !showNavBarState.value) return
                if (isNavInteractingState.value) return
                if (abs(dy) <= abs(dx) || abs(dy) < 0.5f) return

                val prev = scrollAccum.floatValue
                val next = if ((prev > 0f && dy < 0f) || (prev < 0f && dy > 0f)) {
                    dy
                } else {
                    (prev + dy).coerceIn(-hideThresholdPx * 2f, showThresholdPx * 2f)
                }
                scrollAccum.floatValue = next

                if (next <= -hideThresholdPx && isNavVisible) {
                    isNavVisible = false
                } else if (next >= showThresholdPx && !isNavVisible) {
                    isNavVisible = true
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    handleVerticalDelta(consumed.y, consumed.x)
                }
                return Offset.Zero
            }
        }
    }

    val screenContentState = rememberUpdatedState(screenContent)
    val navBarContentState = rememberUpdatedState(navBarContent)
    val fabContentState = rememberUpdatedState(floatingActionContent)
    val bottomClearanceState = rememberUpdatedState(bottomClearance)
    val showLabelsState = rememberUpdatedState(settings.showNavLabels)
    val resolvedState = rememberUpdatedState(resolved)
    val accentArgbState = rememberUpdatedState(themeColors.accent.toArgb())
    val liteBgState = rememberUpdatedState(litePillBackgroundColor)
    val liteBorderState = rememberUpdatedState(litePillBorderColor)
    val effectiveVisibleState = rememberUpdatedState(effectiveVisible)
    val showFabState = rememberUpdatedState(showNavBar && hasFab)

    val navMotionInterpolator = remember { PathInterpolator(0.22f, 1f, 0.36f, 1f) }

    val viewRefs = remember {
        object {
            var backdropSource: BackdropSourceLayout? = null
            var liquidGlass: LiquidGlassView? = null
            var glowView: NavOuterGlowView? = null
            var fabCompose: ComposeView? = null
            var navBarBottomInsetPx: Int = 0
            var lastIsDark: Boolean? = null
            var lastAccentArgb: Int? = null
            var lastUseGlass: Boolean? = null
            var lastBlurDp: Float? = null
            var lastGlassIntensity: Float? = null
            var lastGlassTintArgb: Int? = null
            var lastLiteBgArgb: Int? = null
            var lastLiteBorderArgb: Int? = null
            var lastShowLabels: Boolean? = null
            var lastNavVisible: Boolean? = null
            var lastShowFab: Boolean? = null
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val density = ctx.resources.displayMetrics.density
            val horizMarginPx = (EditionNavbarLayout.HorizontalMarginDp.value * density).roundToInt()
            val maxWidthPx = (EditionNavbarLayout.MaxWidthDp.value * density).roundToInt()
            val pillBottomMarginPx = EditionNavbarLayout.pillBottomMarginPx(navBarBottomInsetPx, density)
            val glowPadPx = (12f * density).roundToInt()

            val rootFrame = FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                clipChildren = false
                clipToPadding = false
            }

            val backdropSource = BackdropSourceLayout(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val contentComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                ViewCompat.setOnApplyWindowInsetsListener(this) { _, _ -> WindowInsetsCompat.CONSUMED }
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(navScrollConnection)
                    ) {
                        screenContentState.value(bottomClearanceState.value)
                    }
                }
            }
            backdropSource.addView(contentComposeView)
            rootFrame.addView(backdropSource)

            val initNavH = (EditionNavbarLayout.pillHeightDp(showLabelsState.value, resolvedState.value.edition) * density).roundToInt()
            val initW = minOf(
                (ctx.resources.displayMetrics.widthPixels - horizMarginPx * 2).coerceAtLeast(1),
                maxWidthPx
            )
            val initHideOffsetPx = EditionNavbarLayout.hideOffsetPx(
                navBarBottomInsetPx = navBarBottomInsetPx,
                showNavLabels = showLabelsState.value,
                density = density,
                edition = resolvedState.value.edition
            )
            val initVisible = effectiveVisibleState.value
            val initResolved = resolvedState.value
            val useGlassInit = initResolved.glassEnabled
            val initGlassTintArgb = android.graphics.Color.TRANSPARENT

            val glowView = NavOuterGlowView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    initW + glowPadPx * 2,
                    initNavH + glowPadPx * 2,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    bottomMargin = (pillBottomMarginPx - glowPadPx).coerceAtLeast(0)
                }
                updateStyle(initResolved.isDark, accentArgbState.value)
                visibility = if (initVisible && useGlassInit) View.VISIBLE else View.GONE
                alpha = if (initVisible) 1f else 0f
                translationY = if (initVisible) 0f else initHideOffsetPx
            }
            rootFrame.addView(glowView)

            val liquidGlass = LiquidGlassView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    initW,
                    initNavH,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    bottomMargin = pillBottomMarginPx
                }
                elevation = 0f
                visibility = if (initVisible) View.VISIBLE else View.GONE
                alpha = if (initVisible) 1f else 0f
                translationY = if (initVisible) 0f else initHideOffsetPx
            }

            val navComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                // CLASSIC's pill lifts above the capsule while it travels; the radius of the bar's
                // own corners still clips the resting pill to the capsule.
                clipChildren = false
                ViewCompat.setOnApplyWindowInsetsListener(this) { _, _ -> WindowInsetsCompat.CONSUMED }
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    navBarContentState.value { interacting -> isNavInteracting = interacting }
                }
            }
            liquidGlass.addView(navComposeView)
            rootFrame.addView(liquidGlass)

            if (useGlassInit) {
                liquidGlass.attachGlass(
                    source = backdropSource,
                    isDarkTheme = initResolved.isDark,
                    cornerRadiusDp = 999f,
                    blurDp = initResolved.effectiveBlurDp,
                    glassIntensity = initResolved.effectiveGlassIntensity,
                    tintColor = initGlassTintArgb
                )
            } else {
                liquidGlass.attachOpaquePill(
                    fillColor = liteBgState.value.copy(alpha = 1f).toArgb(),
                    borderColor = liteBorderState.value.toArgb(),
                    cornerRadiusDp = 999f
                )
            }

            val fabBottomMarginInit = EditionNavbarLayout.fabBottomMarginPx(
                navBarBottomInsetPx = navBarBottomInsetPx,
                showNavLabels = showLabelsState.value,
                pillVisible = initVisible,
                density = density,
                edition = resolvedState.value.edition
            )
            val fabCompose = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM or Gravity.END
                ).apply {
                    rightMargin = horizMarginPx + providedSafeEndPx
                    bottomMargin = fabBottomMarginInit
                }
                visibility = if (showFabState.value) View.VISIBLE else View.GONE
                elevation = 0f
                ViewCompat.setOnApplyWindowInsetsListener(this) { _, _ -> WindowInsetsCompat.CONSUMED }
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    fabContentState.value?.invoke()
                }
            }
            rootFrame.addView(fabCompose)

            fun syncGlassBounds() {
                val availableW = (rootFrame.width - horizMarginPx * 2)
                    .takeIf { it > 0 }
                    ?: (ctx.resources.displayMetrics.widthPixels - horizMarginPx * 2)
                val targetW = minOf(availableW.coerceAtLeast(1), maxWidthPx)
                val targetH = (EditionNavbarLayout.pillHeightDp(showLabelsState.value, resolvedState.value.edition) * density).roundToInt()
                val targetBottom = EditionNavbarLayout.pillBottomMarginPx(viewRefs.navBarBottomInsetPx, density)

                val lp = liquidGlass.layoutParams as FrameLayout.LayoutParams
                if (lp.width != targetW || lp.height != targetH || lp.bottomMargin != targetBottom) {
                    lp.width = targetW
                    lp.height = targetH
                    lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    lp.bottomMargin = targetBottom
                    liquidGlass.layoutParams = lp
                }

                val hLp = glowView.layoutParams as FrameLayout.LayoutParams
                val targetGlowW = targetW + glowPadPx * 2
                val targetGlowH = targetH + glowPadPx * 2
                val targetGlowBottom = (targetBottom - glowPadPx).coerceAtLeast(0)
                if (hLp.width != targetGlowW || hLp.height != targetGlowH || hLp.bottomMargin != targetGlowBottom) {
                    hLp.width = targetGlowW
                    hLp.height = targetGlowH
                    hLp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    hLp.bottomMargin = targetGlowBottom
                    glowView.layoutParams = hLp
                }
            }

            rootFrame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                syncGlassBounds()
            }

            viewRefs.backdropSource = backdropSource
            viewRefs.liquidGlass = liquidGlass
            viewRefs.glowView = glowView
            viewRefs.fabCompose = fabCompose
            viewRefs.navBarBottomInsetPx = navBarBottomInsetPx
            viewRefs.lastIsDark = initResolved.isDark
            viewRefs.lastAccentArgb = accentArgbState.value
            viewRefs.lastUseGlass = useGlassInit
            viewRefs.lastBlurDp = initResolved.effectiveBlurDp
            viewRefs.lastGlassIntensity = initResolved.effectiveGlassIntensity
            viewRefs.lastGlassTintArgb = initGlassTintArgb
            viewRefs.lastLiteBgArgb = liteBgState.value.toArgb()
            viewRefs.lastLiteBorderArgb = liteBorderState.value.toArgb()
            viewRefs.lastShowLabels = showLabelsState.value
            viewRefs.lastNavVisible = initVisible
            viewRefs.lastShowFab = showFabState.value

            rootFrame
        },
        update = { rootFrame ->
            val backdropSource = viewRefs.backdropSource ?: return@AndroidView
            val liquidGlass = viewRefs.liquidGlass ?: return@AndroidView
            val glowView = viewRefs.glowView ?: return@AndroidView
            val fabCompose = viewRefs.fabCompose ?: return@AndroidView
            val viewDensity = rootFrame.resources.displayMetrics.density
            val horizMarginPx = (EditionNavbarLayout.HorizontalMarginDp.value * viewDensity).roundToInt()
            val maxWidthPx = (EditionNavbarLayout.MaxWidthDp.value * viewDensity).roundToInt()
            val glowPadPx = (12f * viewDensity).roundToInt()

            val useGlass = resolved.glassEnabled
            val accentArgb = themeColors.accent.toArgb()
            val glassTintArgb = android.graphics.Color.TRANSPARENT
            val liteBgArgb = litePillBackgroundColor.copy(alpha = 1f).toArgb()
            val liteBorderArgb = litePillBorderColor.toArgb()
            val effectiveBubbleIntensity = if (useGlass) {
                (LiquidGlassLiveState.liveBubbleIntensityOverride ?: resolved.effectiveGlassIntensity).coerceIn(0f, 1f)
            } else {
                0f
            }

            val glassConfigChanged = viewRefs.lastUseGlass != useGlass ||
                viewRefs.lastIsDark != resolved.isDark ||
                viewRefs.lastAccentArgb != accentArgb ||
                viewRefs.lastBlurDp != resolved.effectiveBlurDp ||
                viewRefs.lastGlassTintArgb != glassTintArgb ||
                viewRefs.lastLiteBgArgb != liteBgArgb ||
                viewRefs.lastLiteBorderArgb != liteBorderArgb

            if (glassConfigChanged) {
                viewRefs.lastUseGlass = useGlass
                viewRefs.lastIsDark = resolved.isDark
                viewRefs.lastAccentArgb = accentArgb
                viewRefs.lastBlurDp = resolved.effectiveBlurDp
                viewRefs.lastGlassIntensity = effectiveBubbleIntensity
                viewRefs.lastGlassTintArgb = glassTintArgb
                viewRefs.lastLiteBgArgb = liteBgArgb
                viewRefs.lastLiteBorderArgb = liteBorderArgb

                liquidGlass.elevation = 0f
                if (useGlass) {
                    liquidGlass.attachGlass(
                        source = backdropSource,
                        isDarkTheme = resolved.isDark,
                        cornerRadiusDp = 999f,
                        blurDp = resolved.effectiveBlurDp,
                        glassIntensity = effectiveBubbleIntensity,
                        tintColor = glassTintArgb
                    )
                    glowView.updateStyle(resolved.isDark, accentArgb)
                    glowView.visibility = if (effectiveVisible) View.VISIBLE else View.GONE
                } else {
                    liquidGlass.attachOpaquePill(
                        fillColor = liteBgArgb,
                        borderColor = liteBorderArgb,
                        cornerRadiusDp = 999f
                    )
                    glowView.visibility = View.GONE
                }
            } else if (useGlass && viewRefs.lastGlassIntensity != effectiveBubbleIntensity) {
                viewRefs.lastGlassIntensity = effectiveBubbleIntensity
                liquidGlass.updateBubbleIntensity(effectiveBubbleIntensity)
            }

            if (viewRefs.lastShowLabels != settings.showNavLabels || viewRefs.navBarBottomInsetPx != navBarBottomInsetPx) {
                viewRefs.lastShowLabels = settings.showNavLabels
                viewRefs.navBarBottomInsetPx = navBarBottomInsetPx
                val availableW = (rootFrame.width - horizMarginPx * 2)
                    .takeIf { it > 0 }
                    ?: (rootFrame.resources.displayMetrics.widthPixels - horizMarginPx * 2)
                val targetW = minOf(availableW.coerceAtLeast(1), maxWidthPx)
                val targetH = (EditionNavbarLayout.pillHeightDp(settings.showNavLabels, settings.appEdition) * viewDensity).roundToInt()
                val targetBottom = EditionNavbarLayout.pillBottomMarginPx(navBarBottomInsetPx, viewDensity)

                val lp = liquidGlass.layoutParams as FrameLayout.LayoutParams
                lp.width = targetW
                lp.height = targetH
                lp.bottomMargin = targetBottom
                liquidGlass.layoutParams = lp

                val hLp = glowView.layoutParams as FrameLayout.LayoutParams
                hLp.width = targetW + glowPadPx * 2
                hLp.height = targetH + glowPadPx * 2
                hLp.bottomMargin = (targetBottom - glowPadPx).coerceAtLeast(0)
                glowView.layoutParams = hLp
            }

            val showFabNow = showNavBar && hasFab
            if (viewRefs.lastShowFab != showFabNow || viewRefs.lastNavVisible != effectiveVisible) {
                viewRefs.lastShowFab = showFabNow
                fabCompose.visibility = if (showFabNow) View.VISIBLE else View.GONE
            }
            val fabTargetBottom = EditionNavbarLayout.fabBottomMarginPx(
                navBarBottomInsetPx = navBarBottomInsetPx,
                showNavLabels = settings.showNavLabels,
                pillVisible = effectiveVisible,
                density = viewDensity,
                edition = settings.appEdition
            )
            (fabCompose.layoutParams as? FrameLayout.LayoutParams)?.let { fLp ->
                if (fLp.bottomMargin != fabTargetBottom) {
                    fLp.bottomMargin = fabTargetBottom
                    fabCompose.layoutParams = fLp
                }
            }
            fabCompose.elevation = 0f

            if (viewRefs.lastNavVisible != effectiveVisible) {
                viewRefs.lastNavVisible = effectiveVisible
                val hideOffsetPx = EditionNavbarLayout.hideOffsetPx(
                    navBarBottomInsetPx = navBarBottomInsetPx,
                    showNavLabels = settings.showNavLabels,
                    density = viewDensity,
                    edition = settings.appEdition
                )
                val targetTranslation = if (effectiveVisible) 0f else hideOffsetPx
                val targetAlpha = if (effectiveVisible) 1f else 0f
                val duration = if (reduceMotion) 0L else if (effectiveVisible) 240L else 220L

                liquidGlass.animate().cancel()
                glowView.animate().cancel()

                if (duration == 0L) {
                    liquidGlass.translationY = targetTranslation
                    liquidGlass.alpha = targetAlpha
                    glowView.translationY = targetTranslation
                    glowView.alpha = targetAlpha
                    liquidGlass.visibility = if (effectiveVisible) View.VISIBLE else View.GONE
                    glowView.visibility = if (effectiveVisible && useGlass) View.VISIBLE else View.GONE
                    if (effectiveVisible && useGlass) {
                        backdropSource.invalidate()
                        glowView.invalidate()
                        liquidGlass.invalidate()
                    }
                } else if (effectiveVisible) {
                    if (liquidGlass.visibility != View.VISIBLE) {
                        liquidGlass.translationY = hideOffsetPx
                        liquidGlass.alpha = 0f
                        liquidGlass.visibility = View.VISIBLE
                    }
                    if (useGlass && glowView.visibility != View.VISIBLE) {
                        glowView.translationY = hideOffsetPx
                        glowView.alpha = 0f
                        glowView.visibility = View.VISIBLE
                    }
                    if (useGlass) {
                        backdropSource.invalidate()
                        glowView.invalidate()
                    }
                    liquidGlass.invalidate()

                    liquidGlass.animate()
                        .translationY(0f)
                        .alpha(1f)
                        .setDuration(duration)
                        .setInterpolator(navMotionInterpolator)
                        .withEndAction(null)
                        .start()
                    if (useGlass) {
                        glowView.animate()
                            .translationY(0f)
                            .alpha(1f)
                            .setDuration(duration)
                            .setInterpolator(navMotionInterpolator)
                            .withEndAction(null)
                            .start()
                    }
                } else {
                    liquidGlass.animate()
                        .translationY(hideOffsetPx)
                        .alpha(0f)
                        .setDuration(duration)
                        .setInterpolator(navMotionInterpolator)
                        .withEndAction {
                            liquidGlass.visibility = View.GONE
                        }
                        .start()
                    if (useGlass) {
                        glowView.animate()
                            .translationY(hideOffsetPx)
                            .alpha(0f)
                            .setDuration(duration)
                            .setInterpolator(navMotionInterpolator)
                            .withEndAction {
                                glowView.visibility = View.GONE
                            }
                            .start()
                    } else {
                        glowView.visibility = View.GONE
                    }
                }
            }

            if (useGlass) {
                backdropSource.invalidate()
            }
        }
    )
}

package `in`.evorez.executing.ui.navigation

import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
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
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private tailrec fun findLiquidGlassHost(view: View?): LiquidGlassView? = when (view) {
    null -> null
    is LiquidGlassView -> view
    else -> findLiquidGlassHost(view.parent as? View)
}

internal class NavGestureState(initialPos: Float) {
    var isDragging: Boolean = false
    val dragPosition = mutableFloatStateOf(initialPos)
    val dragStretch = mutableFloatStateOf(0f)
    val dragBend = mutableFloatStateOf(0f)
}

/**
 * Crisp custom line icons matching the frosted capsule navbar design:
 * - [Home]: Soft rounded gable roof + arched doorway cutout
 * - [Habits]: Uniform outline circle + rounded checkmark
 * - [Planner]: Rounded calendar frame + twin top rings + 3x2 dot grid
 * - [Insights]: 4 ascending vertical rounded bars
 */
object ExecutingNavbarIcons {
    val Home: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.6f, 10.6f)
                lineTo(11.1f, 4.2f)
                quadTo(12f, 3.4f, 12.9f, 4.2f)
                lineTo(20.4f, 10.6f)
                quadTo(21f, 11.2f, 21f, 12.0f)
                lineTo(21f, 18.2f)
                quadTo(21f, 20.2f, 19f, 20.2f)
                lineTo(15.1f, 20.2f)
                lineTo(15.1f, 15.8f)
                quadTo(15.1f, 13.7f, 13.3f, 13.7f)
                lineTo(10.7f, 13.7f)
                quadTo(8.9f, 13.7f, 8.9f, 15.8f)
                lineTo(8.9f, 20.2f)
                lineTo(5f, 20.2f)
                quadTo(3f, 20.2f, 3f, 18.2f)
                lineTo(3f, 12.0f)
                quadTo(3f, 11.2f, 3.6f, 10.6f)
                close()
            }
        }.build()
    }

    val Habits: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarHabits",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                arcTo(8.8f, 8.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 3.2f)
                close()
                moveTo(8.4f, 12.2f)
                lineTo(10.9f, 14.7f)
                lineTo(15.8f, 9.5f)
            }
        }.build()
    }

    val Planner: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarPlanner",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Rounded outer calendar body
                moveTo(6.2f, 5.5f)
                lineTo(17.8f, 5.5f)
                quadTo(20.5f, 5.5f, 20.5f, 8.2f)
                lineTo(20.5f, 17.5f)
                quadTo(20.5f, 20.2f, 17.8f, 20.2f)
                lineTo(6.2f, 20.2f)
                quadTo(3.5f, 20.2f, 3.5f, 17.5f)
                lineTo(3.5f, 8.2f)
                quadTo(3.5f, 5.5f, 6.2f, 5.5f)
                close()
                // Two top ring lugs
                moveTo(8.3f, 3.3f)
                lineTo(8.3f, 6.4f)
                moveTo(15.7f, 3.3f)
                lineTo(15.7f, 6.4f)
            }
            // 3x2 grid of crisp calendar dots
            val xs = listOf(7.8f, 12.0f, 16.2f)
            val ys = listOf(11.3f, 15.3f)
            for (y in ys) {
                for (x in xs) {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(x, y - 1.0f)
                        arcTo(1.0f, 1.0f, 0f, true, true, x - 0.01f, y - 1.0f)
                        close()
                    }
                }
            }
        }.build()
    }

    val Insights: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarInsights",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.3f, 16.4f)
                lineTo(5.3f, 19.3f)
                moveTo(9.7f, 13.0f)
                lineTo(9.7f, 19.3f)
                moveTo(14.3f, 9.4f)
                lineTo(14.3f, 19.3f)
                moveTo(18.7f, 5.4f)
                lineTo(18.7f, 19.3f)
            }
        }.build()
    }

    val Focus: ImageVector by lazy {
        ImageVector.Builder(
            name = "NavbarFocus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4.0f)
                arcTo(8.0f, 8.0f, 0f, true, false, 12f, 20.0f)
                arcTo(8.0f, 8.0f, 0f, true, false, 12f, 4.0f)
                moveTo(12f, 8.8f)
                arcTo(3.2f, 3.2f, 0f, true, false, 12f, 15.2f)
                arcTo(3.2f, 3.2f, 0f, true, false, 12f, 8.8f)
            }
        }.build()
    }
}

/**
 * EXECUTING Universal Liquid Glass Navigation Bar (Basic Appearance wrapper).
 * Delegates directly to [SharedLiquidGlassPillEngine] so Basic and all 8 Special Editions
 * share the single authoritative optical Liquid Glass engine.
 */
@Composable
fun ExecutingBottomNavBar(
    selectedTab: PrimaryTab,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier,
    useExternalGlassSurface: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    showFocusTab: Boolean = false,
    isFocusSelected: Boolean = false,
    onSelectFocus: () -> Unit = {}
) {
    val settings = ExecutingTheme.settings
    val colors = ExecutingTheme.colors
    val tabs = PrimaryTab.entries
    val items = remember(tabs, showFocusTab) {
        if (!showFocusTab) {
            tabs.map { tab ->
                EditionNavItem(
                    label = tab.label,
                    selectedIcon = tab.unselectedIcon,
                    unselectedIcon = tab.unselectedIcon
                )
            }
        } else {
            listOf(
                EditionNavItem(PrimaryTab.HOME.label, PrimaryTab.HOME.unselectedIcon, PrimaryTab.HOME.unselectedIcon),
                EditionNavItem(PrimaryTab.TASKS.label, PrimaryTab.TASKS.unselectedIcon, PrimaryTab.TASKS.unselectedIcon),
                EditionNavItem("Focus", ExecutingNavbarIcons.Focus, ExecutingNavbarIcons.Focus),
                EditionNavItem(PrimaryTab.STATS.label, PrimaryTab.STATS.unselectedIcon, PrimaryTab.STATS.unselectedIcon)
            )
        }
    }
    val selectedIndex = if (!showFocusTab) {
        tabs.indexOf(selectedTab).coerceAtLeast(0)
    } else if (isFocusSelected) {
        2
    } else {
        when (selectedTab) {
            PrimaryTab.HOME -> 0
            PrimaryTab.TASKS -> 1
            PrimaryTab.STATS -> 3
        }
    }
    val inactiveColor = if (colors.isDark) Color(0xFFB5BAC7) else Color(0xFF2D323C)
    val capsuleShape = RoundedCornerShape(ExecutingRadii.pill)
    val navHeight = EditionNavbarLayout.pillHeightDp(settings.showNavLabels).dp

    val pillContent: @Composable (Modifier) -> Unit = { pillModifier ->
        SharedLiquidGlassPillEngine(
            items = items,
            selectedIndex = selectedIndex,
            onSelectIndex = { idx ->
                if (!showFocusTab) {
                    onSelectTab(tabs[idx])
                } else {
                    when (idx) {
                        0 -> onSelectTab(PrimaryTab.HOME)
                        1 -> onSelectTab(PrimaryTab.TASKS)
                        2 -> onSelectFocus()
                        3 -> onSelectTab(PrimaryTab.STATS)
                    }
                }
            },
            accentColor = colors.accent,
            activeContentColor = colors.accent,
            inactiveContentColor = inactiveColor,
            liteLensFillColor = Color.Transparent,
            liteLensBorderColor = colors.accent.copy(alpha = 0.68f),
            showLabels = settings.showNavLabels,
            onInteractionChanged = onInteractionChanged,
            modifier = pillModifier
        )
    }

    if (useExternalGlassSurface) {
        pillContent(
            modifier
                .fillMaxSize()
                .background(Color.Transparent)
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    start = EditionNavbarLayout.HorizontalMarginDp,
                    end = EditionNavbarLayout.HorizontalMarginDp,
                    bottom = EditionNavbarLayout.PillBottomMarginDp
                ),
            contentAlignment = Alignment.Center
        ) {
            val blurFallbackMod = LiquidGlassShader.createBackdropBlurModifier(
                enabled = !ExecutingTheme.resolved.liteMode && ExecutingTheme.resolved.glassEnabled,
                radiusPx = 22f
            )
            pillContent(
                Modifier
                    .widthIn(max = EditionNavbarLayout.MaxWidthDp)
                    .fillMaxWidth()
                    .height(navHeight)
                    .shadow(
                        elevation = if (colors.isDark) 16.dp else 12.dp,
                        shape = capsuleShape,
                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.14f)
                    )
                    .clip(capsuleShape)
                    .then(blurFallbackMod)
                    .background(
                        brush = if (ExecutingTheme.resolved.liteMode) {
                            Brush.verticalGradient(listOf(colors.surfaceElevated, colors.surfaceElevated))
                        } else if (colors.isDark) {
                            Brush.verticalGradient(listOf(Color(0xB8181C28), Color(0x9C121622)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xD8FFFFFF), Color(0xBCEDF1F5)))
                        },
                        shape = capsuleShape
                    )
                    .border(
                        width = 1.05.dp,
                        brush = Brush.verticalGradient(
                            colors = if (colors.isDark) {
                                listOf(Color(0x5AFFFFFF), Color(0x22FFFFFF), Color(0x34FFFFFF))
                            } else {
                                listOf(Color(0xFCFFFFFF), Color(0xCCFFFFFF), Color(0xEBFFFFFF))
                            }
                        ),
                        shape = capsuleShape
                    )
            )
        }
    }
}

/**
 * Single authoritative Liquid Glass pill engine shared across Basic Appearance and all Special Editions.
 *
 * Restores the original EXECUTING Liquid Glass experience:
 * - Immediate 1:1 horizontal finger tracking ([NavPhysics]) without premature tab switching.
 * - Velocity-aware spring settling with elastic squash-and-stretch + bendy directional shear.
 * - AGSL RuntimeShader optical refraction over tab icons/labels on Android 13+ during interaction.
 * - Multi-layer optical glass lens: exterior accent glow, translucent optical interior + optional
 *   edition tint glaze, upper specular highlight dome, crisp accent-colored outer ring, and inner catchlight.
 * - Clean Lite Mode bypass: lightweight opaque active capsule with zero blur/refraction/glow.
 */
@Composable

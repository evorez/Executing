package `in`.evorez.executing.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * P16 — iOS base appearance language.
 *
 * The single place where Apple-platform conventions that apply to *every* edition live. Edition
 * personalities (Neon glow, Lumina black, Mochi clay, Aura gradient, Vertex terminal) keep their
 * own colour, type and motion files; nothing here overrides an edition identity, it only replaces
 * the Material-isms that read as "Android app" with the UIKit equivalents:
 *
 *  - no ripple — a press dims the control to [PressDimAlpha] for the duration of the touch, the way
 *    `UIControl.isHighlighted` behaves; the dim is clipped to the component's own drawing, so pills
 *    and capsules never show a square highlight;
 *  - UIKit control metrics — 44dp minimum hit area, 50dp default control height, 16dp sheet corners;
 *  - UIKit motion curves — entrances `easeOut`, exits `easeIn`, and a critically damped default
 *    spring so nothing overshoots unless an edition asks for it.
 */
object ExecutingIOS {

    /** Apple HIG minimum hit area. Android's 48dp floor is larger, so this is a floor, not a cap. */
    val touchTarget: Dp = 44.dp

    /** Default control height (UIKit's 50pt pill buttons). */
    val controlHeight: Dp = 50.dp

    /** Compact control height for inline chips and toolbar buttons. */
    val compactControlHeight: Dp = 34.dp

    /** Modal sheet corner radius. iOS sheets are much tighter than Material's 28dp. */
    val sheetRadius: Dp = 16.dp

    /** Alert/dialog corner radius (UIKit 14pt reads as ~18dp on a 3x phone). */
    val dialogRadius: Dp = 18.dp

    /** How far a pressed control dims. */
    const val PressDimAlpha: Float = 0.84f

    /** Default UIKit-style entrance curve: fast start, long settle, no overshoot. */
    val EnterEasing: Easing = CubicBezierEasing(0.25f, 0.6f, 0.2f, 1f)

    /** Default UIKit-style exit curve: gentle start, decisive end. */
    val ExitEasing: Easing = CubicBezierEasing(0.4f, 0f, 0.9f, 0.4f)

    /** Standard symmetric curve (UIKit's `curveEaseInOut`). */
    val StandardEasing: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    /** Critically damped: no bounce, matches UIKit's default spring. */
    const val SpringDamping: Float = 1.0f
    const val SpringStiffness: Float = 420f

    /** Modal sheet shape: rounded on top only, tight radius, no drift. */
    fun sheetShape(): RoundedCornerShape = RoundedCornerShape(topStart = sheetRadius, topEnd = sheetRadius)

    /** Alert/dialog shape. */
    fun dialogShape(): RoundedCornerShape = RoundedCornerShape(dialogRadius)

    /** Card shape — same 18dp band the design tokens already enforce. */
    fun cardShape(radius: Dp = ExecutingRadii.card): RoundedCornerShape = RoundedCornerShape(radius)

    /**
     * The app-wide interaction indication. Replaces Material's ripple with a UIKit-style
     * press dim. Cheap to create (IndicationNodeFactory), so it is safe to hand out per-frame.
     */
    fun indication(): IndicationNodeFactory = IosPressIndication
}

/**
 * UIKit `isHighlighted`: while the pointer/finger is down, the control's own pixels are dimmed.
 * Implemented with an alpha layer so the dim follows the component's real shape — a capsule dims
 * like a capsule, a card dims like a card, and nothing spills outside rounded corners.
 */
@Stable
object IosPressIndication : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        IosPressNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = -1
}

private class IosPressNode(
    private val interactionSource: InteractionSource
) : Modifier.Node(), DrawModifierNode {

    private var pressed by mutableStateOf(false)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressed = true
                    is PressInteraction.Release,
                    is PressInteraction.Cancel -> pressed = false
                }
            }
        }
    }

    override fun onDetach() {
        pressed = false
    }

    override fun ContentDrawScope.draw() {
        if (!pressed) {
            drawContent()
            return
        }
        drawIntoCanvas { canvas ->
            val paint = Paint()
            paint.alpha = ExecutingIOS.PressDimAlpha
            canvas.saveLayer(Rect(Offset.Zero, size), paint)
            drawContent()
            canvas.restore()
        }
    }
}

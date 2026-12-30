package `in`.evorez.executing.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.AppEdition

/**
 * Corner language is the one identity dimension that survives a greyscale screenshot and does not
 * fight the user: colour is already per-edition, typography belongs to the user's font choice, and
 * motion is already per-edition in [ExecutingMotionTokens]. Shape was the dimension every edition
 * shared — four editions rendered on identical 12/18/16/18 radii, so swapping editions moved hue and
 * nothing else.
 *
 * Only the *radius band* changes here. The structure of every shape stays what it was (sheets rounded
 * on the top edge only, dialogs rounded on all four), so a surface cannot lose its corner treatment —
 * it only gains or loses millimetres.
 *
 * PROTECTED: [AppEdition.LUMINA] and [AppEdition.MOCHI] resolve to [Legacy] — the exact values the
 * theme handed out before this file existed. Their rendering is unchanged by construction, and
 * `scripts/theme_integrity.py` fingerprints their palette builders and every shared line that
 * mentions them, so an accidental edit to their path fails the gate.
 */
@Immutable
data class EditionGeometry(
    val controlRadius: Dp,
    val cardRadius: Dp,
    val sheetRadius: Dp,
    val dialogRadius: Dp
)

object EditionGeometries {

    /** Pre-existing band. Lumina and Mochi keep rendering on exactly this. */
    val Legacy = EditionGeometry(
        controlRadius = ExecutingRadii.sm,
        cardRadius = ExecutingRadii.card,
        sheetRadius = ExecutingIOS.sheetRadius,
        dialogRadius = ExecutingIOS.dialogRadius
    )

    fun forEdition(edition: AppEdition): EditionGeometry = when (edition) {
        // Base appearance: the calibrated default — a touch tighter than the legacy band so cards
        // read as surfaces rather than bubbles, still soft enough for a daily-use app.
        AppEdition.CLASSIC -> EditionGeometry(
            controlRadius = 10.dp,
            cardRadius = 14.dp,
            sheetRadius = 14.dp,
            dialogRadius = 16.dp
        )
        // Vertex: flat geometric precision. Almost-square corners read as instruments, not toys.
        AppEdition.VERTEX -> EditionGeometry(
            controlRadius = 6.dp,
            cardRadius = 10.dp,
            sheetRadius = 10.dp,
            dialogRadius = 12.dp
        )
        // Neon: electric, soft-tech. Wider radii let the glow hug the surface edge.
        AppEdition.NEON -> EditionGeometry(
            controlRadius = 14.dp,
            cardRadius = 20.dp,
            sheetRadius = 22.dp,
            dialogRadius = 22.dp
        )
        // Aura: editorial. Architectural edges, the corner equivalent of a hairline rule.
        AppEdition.AURA -> EditionGeometry(
            controlRadius = 2.dp,
            cardRadius = 6.dp,
            sheetRadius = 8.dp,
            dialogRadius = 10.dp
        )
        // Protected. Not a design decision — a promise.
        AppEdition.LUMINA, AppEdition.MOCHI -> Legacy
    }
}

/** Material slots for this geometry. Structure matches the legacy mapping exactly. */
fun EditionGeometry.toShapes(): Shapes = Shapes(
    extraSmall = RoundedCornerShape(controlRadius),
    small = RoundedCornerShape(controlRadius),
    medium = RoundedCornerShape(cardRadius),
    large = RoundedCornerShape(topStart = sheetRadius, topEnd = sheetRadius),
    extraLarge = RoundedCornerShape(dialogRadius)
)

val LocalEditionGeometry = staticCompositionLocalOf { EditionGeometries.Legacy }

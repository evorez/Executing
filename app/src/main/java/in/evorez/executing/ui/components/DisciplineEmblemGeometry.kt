package `in`.evorez.executing.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.DisciplineRank
import kotlin.math.cos
import kotlin.math.sin
import android.graphics.Path as AndroidPath

/**
 * Detail tier resolved from rendered badge size so badges remain razor-sharp
 * at compact Home header sizes (36-48dp) while revealing rich bevels, filigree,
 * and gemstone facets in collection (88-112dp), hero (120-150dp), and
 * inspector (180-220dp) views.
 */
enum class BadgeDetailTier {
    COMPACT,
    COLLECTION,
    HERO,
    INSPECTOR;

    companion object {
        fun forSize(size: Dp): BadgeDetailTier = when {
            size <= 48.dp -> COMPACT
            size < 120.dp -> COLLECTION
            size < 180.dp -> HERO
            else -> INSPECTOR
        }
    }
}

@Immutable
data class EmblemLayer(
    val composePath: Path,
    val androidPath: AndroidPath,
    val role: EmblemLayerRole,
    val minTier: BadgeDetailTier = BadgeDetailTier.COMPACT
)

enum class EmblemLayerRole {
    WING_HI,
    WING_MID,
    WING_DARK,
    WING_ACCENT,
    CROWN_MAIN,
    CROWN_ACCENT,
    OUTER_FRAME,
    OUTER_LEFT_BEVEL,
    INNER_CHAMBER,
    INNER_LEFT_BEVEL,
    CORE_HI,
    CORE_MID,
    CORE_DARK,
    CORE_GEM,
    CORE_ACCENT,
    DETAIL_HIGHLIGHT
}

/**
 * Process-wide cached vector geometry on a normalized 0..100 coordinate grid.
 * Prevents per-frame Path() allocations during scrolling and animation.
 */
object DisciplineEmblemGeometryCache {

    private val unrankedLayers: List<EmblemLayer> by lazy { buildUnranked() }
    private val initiateLayers: List<EmblemLayer> by lazy { buildInitiate() }
    private val disciplinedLayers: List<EmblemLayer> by lazy { buildDisciplined() }
    private val vanguardLayers: List<EmblemLayer> by lazy { buildVanguard() }
    private val eliteLayers: List<EmblemLayer> by lazy { buildElite() }
    private val ascendantLayers: List<EmblemLayer> by lazy { buildAscendant() }
    private val sovereignLayers: List<EmblemLayer> by lazy { buildSovereign() }
    private val immortalLayers: List<EmblemLayer> by lazy { buildImmortal() }
    private val executorLayers: List<EmblemLayer> by lazy { buildExecutor() }

    fun layersFor(rank: DisciplineRank): List<EmblemLayer> = when (rank) {
        DisciplineRank.UNRANKED -> unrankedLayers
        DisciplineRank.INITIATE -> initiateLayers
        DisciplineRank.DISCIPLINED -> disciplinedLayers
        DisciplineRank.VANGUARD -> vanguardLayers
        DisciplineRank.ELITE -> eliteLayers
        DisciplineRank.ASCENDANT -> ascendantLayers
        DisciplineRank.SOVEREIGN -> sovereignLayers
        DisciplineRank.IMMORTAL -> immortalLayers
        DisciplineRank.THE_EXECUTOR -> executorLayers
    }

    private fun poly(
        role: EmblemLayerRole,
        minTier: BadgeDetailTier = BadgeDetailTier.COMPACT,
        vararg pts: Pair<Float, Float>
    ): EmblemLayer {
        val cp = Path()
        val ap = AndroidPath()
        pts.forEachIndexed { idx, (x, y) ->
            if (idx == 0) {
                cp.moveTo(x, y)
                ap.moveTo(x, y)
            } else {
                cp.lineTo(x, y)
                ap.lineTo(x, y)
            }
        }
        cp.close()
        ap.close()
        return EmblemLayer(cp, ap, role, minTier)
    }

    private fun octPts(cx: Float, cy: Float, rx: Float, ry: Float): Array<Pair<Float, Float>> =
        Array(8) { i ->
            val rad = Math.toRadians(i * 45.0 - 22.5)
            (cx + (rx * cos(rad)).toFloat()) to (cy + (ry * sin(rad)).toFloat())
        }

    private fun hexPts(cx: Float, cy: Float, rx: Float, ry: Float): Array<Pair<Float, Float>> =
        Array(6) { i ->
            val rad = Math.toRadians(i * 60.0 - 90.0)
            (cx + (rx * cos(rad)).toFloat()) to (cy + (ry * sin(rad)).toFloat())
        }

    private fun leftHalf(pts: Array<Pair<Float, Float>>): Array<Pair<Float, Float>> =
        pts.filter { it.first <= 50.5f }.toTypedArray()

    private fun buildUnranked(): List<EmblemLayer> {
        val outer = hexPts(50f, 50f, 36f, 40f)
        val inner = hexPts(50f, 50f, 27f, 30f)
        return listOf(
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.CORE_DARK, BadgeDetailTier.COMPACT, 50f to 31f, 61f to 50f, 50f to 69f, 39f to 50f),
            poly(EmblemLayerRole.CORE_MID, BadgeDetailTier.COLLECTION, 50f to 31f, 50f to 69f, 39f to 50f)
        )
    }

    private fun buildInitiate(): List<EmblemLayer> {
        val outer = arrayOf(
            50f to 10f, 80f to 21f, 77f to 55f, 66f to 76f,
            50f to 90f, 34f to 76f, 23f to 55f, 20f to 21f
        )
        val inner = arrayOf(
            50f to 17f, 73f to 26f, 70f to 54f, 61f to 71f,
            50f to 82f, 39f to 71f, 30f to 54f, 27f to 26f
        )
        return listOf(
            // Riveted shoulder lugs
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COLLECTION, 24f to 22f, 16f to 25f, 17f to 35f, 23f to 34f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 76f to 22f, 84f to 25f, 83f to 35f, 77f to 34f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // Spearhead blade + forged steel chevron
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COMPACT, 50f to 24f, 50f to 74f, 44f to 61f, 45f to 34f),
            poly(EmblemLayerRole.CORE_MID, BadgeDetailTier.COMPACT, 50f to 24f, 55f to 34f, 56f to 61f, 50f to 74f),
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COMPACT, 36f to 42f, 50f to 55f, 64f to 42f, 61f to 38f, 50f to 49f, 39f to 38f),
            poly(EmblemLayerRole.DETAIL_HIGHLIGHT, BadgeDetailTier.HERO, 48.5f to 27f, 50f to 25f, 50f to 47f, 48.5f to 47f)
        )
    }

    private fun buildDisciplined(): List<EmblemLayer> {
        val outer = octPts(50f, 50f, 37f, 39f)
        val inner = octPts(50f, 50f, 27.5f, 29.5f)
        return listOf(
            // Top & bottom bronze bastion clamp lugs
            poly(EmblemLayerRole.CROWN_MAIN, BadgeDetailTier.COLLECTION, 41f to 7f, 59f to 7f, 56f to 15f, 44f to 15f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 44f to 85f, 56f to 85f, 59f to 93f, 41f to 93f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // Twin stacked bronze discipline chevrons + ember diamond
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COMPACT, 34f to 44f, 50f to 30f, 66f to 44f, 61f to 48f, 50f to 38f, 39f to 48f),
            poly(EmblemLayerRole.CORE_GEM, BadgeDetailTier.COMPACT, 34f to 57f, 50f to 43f, 66f to 57f, 61f to 61f, 50f to 51f, 39f to 61f),
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COMPACT, 50f to 56f, 57f to 65f, 50f to 74f, 43f to 65f),
            poly(EmblemLayerRole.CORE_MID, BadgeDetailTier.COLLECTION, 50f to 56f, 57f to 65f, 50f to 74f)
        )
    }

    private fun buildVanguard(): List<EmblemLayer> {
        val outer = arrayOf(50f to 12f, 76f to 25f, 72f to 60f, 50f to 89f, 28f to 60f, 24f to 25f)
        val inner = arrayOf(50f to 20f, 68f to 30f, 65f to 57f, 50f to 80f, 35f to 57f, 32f to 30f)
        return listOf(
            // Swept dual-blade flank wings
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COMPACT, 29f to 31f, 4f to 17f, 10f to 40f, 26f to 46f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COMPACT, 71f to 31f, 96f to 17f, 90f to 40f, 74f to 46f),
            poly(EmblemLayerRole.WING_ACCENT, BadgeDetailTier.COLLECTION, 27f to 46f, 9f to 44f, 16f to 59f, 28f to 57f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 73f to 46f, 91f to 44f, 84f to 59f, 72f to 57f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // Crossed Vanguard twin blades + ice-sapphire core
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COMPACT, 37f to 66f, 60f to 31f, 64f to 34f, 41f to 69f),
            poly(EmblemLayerRole.CORE_MID, BadgeDetailTier.COMPACT, 63f to 66f, 40f to 31f, 36f to 34f, 59f to 69f),
            poly(EmblemLayerRole.CORE_GEM, BadgeDetailTier.COMPACT, 50f to 36f, 58f to 49f, 50f to 62f, 42f to 49f),
            poly(EmblemLayerRole.DETAIL_HIGHLIGHT, BadgeDetailTier.COLLECTION, 50f to 36f, 50f to 62f, 42f to 49f)
        )
    }

    private fun buildElite(): List<EmblemLayer> {
        val outer = arrayOf(
            50f to 15f, 76f to 26f, 75f to 57f, 64f to 78f,
            50f to 89f, 36f to 78f, 25f to 57f, 24f to 26f
        )
        val inner = arrayOf(
            50f to 23f, 68f to 32f, 67f to 55f, 58f to 72f,
            50f to 80f, 42f to 72f, 33f to 55f, 32f to 32f
        )
        return listOf(
            // Stepped golden pauldrons + apex spear
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COMPACT, 28f to 27f, 5f to 22f, 8f to 36f, 26f to 39f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COMPACT, 72f to 27f, 95f to 22f, 92f to 36f, 74f to 39f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COLLECTION, 26f to 41f, 10f to 39f, 14f to 52f, 27f to 53f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 74f to 41f, 90f to 39f, 86f to 52f, 73f to 53f),
            poly(EmblemLayerRole.CROWN_MAIN, BadgeDetailTier.COMPACT, 42f to 19f, 50f to 7f, 58f to 19f, 50f to 15f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // 4-point starburst + amber jewel
            poly(
                EmblemLayerRole.CORE_HI,
                BadgeDetailTier.COMPACT,
                50f to 29f, 54f to 45f, 67f to 50f, 54f to 55f,
                50f to 71f, 46f to 55f, 33f to 50f, 46f to 45f
            ),
            poly(EmblemLayerRole.CORE_GEM, BadgeDetailTier.COMPACT, 50f to 41f, 57f to 50f, 50f to 59f, 43f to 50f),
            poly(EmblemLayerRole.DETAIL_HIGHLIGHT, BadgeDetailTier.HERO, 50f to 41f, 50f to 59f, 43f to 50f)
        )
    }

    private fun buildAscendant(): List<EmblemLayer> {
        val outer = hexPts(50f, 53f, 30f, 36f)
        val inner = hexPts(50f, 53f, 22.5f, 27.5f)
        return listOf(
            // Ascending amethyst pinions (3 tiers)
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COMPACT, 30f to 29f, 3f to 13f, 7f to 23f, 30f to 39f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COMPACT, 70f to 29f, 97f to 13f, 93f to 23f, 70f to 39f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COLLECTION, 30f to 39f, 6f to 27f, 10f to 37f, 30f to 48f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COLLECTION, 70f to 39f, 94f to 27f, 90f to 37f, 70f to 48f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 30f to 48f, 11f to 42f, 15f to 52f, 30f to 57f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 70f to 48f, 89f to 42f, 85f to 52f, 70f to 57f),
            // Twin-spire ascendant crown
            poly(EmblemLayerRole.CROWN_MAIN, BadgeDetailTier.COMPACT, 37f to 22f, 41f to 10f, 47f to 17f, 50f to 6f, 53f to 17f, 59f to 10f, 63f to 22f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // Tall marquise amethyst crystal
            poly(EmblemLayerRole.CORE_GEM, BadgeDetailTier.COMPACT, 50f to 32f, 61f to 52f, 50f to 74f, 39f to 52f),
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COMPACT, 50f to 32f, 50f to 74f, 39f to 52f),
            poly(EmblemLayerRole.CORE_ACCENT, BadgeDetailTier.COLLECTION, 50f to 42f, 55f to 52f, 50f to 63f, 45f to 52f)
        )
    }

    private fun buildSovereign(): List<EmblemLayer> {
        val outer = arrayOf(
            50f to 18f, 76f to 28f, 74f to 59f, 62f to 79f,
            50f to 90f, 38f to 79f, 26f to 59f, 24f to 28f
        )
        val inner = arrayOf(
            50f to 25f, 68f to 33f, 66f to 57f, 57f to 73f,
            50f to 81f, 43f to 73f, 34f to 57f, 32f to 33f
        )
        val gemOuter = hexPts(50f, 53f, 15f, 17.5f)
        val gemInner = hexPts(50f, 53f, 8f, 9.5f)
        return listOf(
            // Tri-plume platinum wings
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COMPACT, 28f to 26f, 2f to 16f, 5.5f to 25f, 29f to 36f),
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COMPACT, 72f to 26f, 98f to 16f, 94.5f to 25f, 71f to 36f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COLLECTION, 28f to 36f, 5f to 29f, 8.5f to 38f, 29f to 46f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COLLECTION, 72f to 36f, 95f to 29f, 91.5f to 38f, 71f to 46f),
            poly(EmblemLayerRole.WING_ACCENT, BadgeDetailTier.COLLECTION, 29f to 46f, 9f to 43f, 12.5f to 52f, 29f to 56f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 71f to 46f, 91f to 43f, 87.5f to 52f, 71f to 56f),
            // Imperial platinum crown with sapphire centerpiece
            poly(EmblemLayerRole.CROWN_MAIN, BadgeDetailTier.COMPACT, 33f to 23f, 36f to 11f, 43f to 17f, 50f to 6f, 57f to 17f, 64f to 11f, 67f to 23f),
            poly(EmblemLayerRole.CROWN_ACCENT, BadgeDetailTier.COLLECTION, 50f to 10f, 53f to 16f, 50f to 21f, 47f to 16f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // Hexagonal royal sapphire gem + inner platinum table
            poly(EmblemLayerRole.CORE_GEM, BadgeDetailTier.COMPACT, *gemOuter),
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COLLECTION, *leftHalf(gemOuter)),
            poly(EmblemLayerRole.CORE_ACCENT, BadgeDetailTier.COMPACT, *gemInner)
        )
    }

    private fun buildImmortal(): List<EmblemLayer> {
        val outer = arrayOf(
            50f to 16f, 76f to 28f, 77f to 58f, 64f to 78f,
            50f to 90f, 36f to 78f, 23f to 58f, 24f to 28f
        )
        val inner = arrayOf(
            50f to 23f, 69f to 33f, 69f to 56f, 59f to 72f,
            50f to 81f, 41f to 72f, 31f to 56f, 31f to 33f
        )
        return listOf(
            // Quad luminous emerald & titanium wings
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COMPACT, 29f to 25f, 2f to 15f, 5.5f to 23.5f, 30f to 36f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COMPACT, 71f to 25f, 98f to 15f, 94.5f to 23.5f, 70f to 36f),
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COMPACT, 29f to 35f, 4f to 28f, 7.5f to 36.5f, 30f to 46f),
            poly(EmblemLayerRole.WING_ACCENT, BadgeDetailTier.COMPACT, 71f to 35f, 96f to 28f, 92.5f to 36.5f, 70f to 46f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COLLECTION, 30f to 45f, 8f to 42f, 11.5f to 50.5f, 30f to 56f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COLLECTION, 70f to 45f, 92f to 42f, 88.5f to 50.5f, 70f to 56f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 30f to 54f, 14f to 54f, 17.5f to 62f, 30f to 64f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 70f to 54f, 86f to 54f, 82.5f to 62f, 70f to 64f),
            // Celestial emerald spire crown
            poly(EmblemLayerRole.CROWN_MAIN, BadgeDetailTier.COMPACT, 40f to 20f, 45f to 11f, 50f to 5f, 55f to 11f, 60f to 20f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // Luminous emerald 8-point star prism
            poly(
                EmblemLayerRole.CORE_GEM,
                BadgeDetailTier.COMPACT,
                50f to 31f, 55f to 46f, 68f to 52f, 55f to 58f,
                50f to 74f, 45f to 58f, 32f to 52f, 45f to 46f
            ),
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COMPACT, 50f to 39f, 57f to 52f, 50f to 65f, 43f to 52f),
            poly(EmblemLayerRole.DETAIL_HIGHLIGHT, BadgeDetailTier.HERO, 50f to 39f, 50f to 65f, 43f to 52f)
        )
    }

    private fun buildExecutor(): List<EmblemLayer> {
        val outer = arrayOf(
            50f to 17f, 76f to 27f, 79f to 54f, 66f to 77f,
            50f to 91f, 34f to 77f, 21f to 54f, 24f to 27f
        )
        val inner = arrayOf(
            50f to 23f, 68f to 32f, 71f to 53f, 60f to 72f,
            50f to 82f, 40f to 72f, 29f to 53f, 32f to 32f
        )
        val mono = arrayOf(
            50f to 32f, 63f to 44f, 63f to 60f, 50f to 73f, 37f to 60f, 37f to 44f
        )
        return listOf(
            // Wide 24k molten-gold & platinum execution wings (4 tiers)
            poly(EmblemLayerRole.WING_ACCENT, BadgeDetailTier.COMPACT, 30f to 25f, 1f to 14f, 4.5f to 22f, 31f to 35f),
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COMPACT, 70f to 25f, 99f to 14f, 95.5f to 22f, 69f to 35f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COMPACT, 30f to 34f, 3f to 26f, 6.5f to 34f, 31f to 44f),
            poly(EmblemLayerRole.WING_MID, BadgeDetailTier.COMPACT, 70f to 34f, 97f to 26f, 93.5f to 34f, 69f to 44f),
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COLLECTION, 30f to 43f, 6f to 39f, 9.5f to 47f, 31f to 53f),
            poly(EmblemLayerRole.WING_HI, BadgeDetailTier.COLLECTION, 70f to 43f, 94f to 39f, 90.5f to 47f, 69f to 53f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 31f to 52f, 11f to 51f, 14.5f to 59f, 31f to 63f),
            poly(EmblemLayerRole.WING_DARK, BadgeDetailTier.COLLECTION, 69f to 52f, 89f to 51f, 85.5f to 59f, 69f to 63f),
            // 5-point apex sovereign crown + platinum center spire
            poly(
                EmblemLayerRole.CROWN_MAIN,
                BadgeDetailTier.COMPACT,
                32f to 23f, 36f to 11f, 42f to 17f, 46f to 8f, 50f to 14f,
                54f to 8f, 58f to 17f, 64f to 11f, 68f to 23f
            ),
            poly(EmblemLayerRole.CROWN_ACCENT, BadgeDetailTier.COMPACT, 50f to 4f, 53f to 10f, 50f to 16f, 47f to 10f),
            poly(EmblemLayerRole.OUTER_FRAME, BadgeDetailTier.COMPACT, *outer),
            poly(EmblemLayerRole.OUTER_LEFT_BEVEL, BadgeDetailTier.COMPACT, *leftHalf(outer)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, *inner),
            poly(EmblemLayerRole.INNER_LEFT_BEVEL, BadgeDetailTier.COLLECTION, *leftHalf(inner)),
            // Golden monolith + obsidian diamond + platinum core star
            poly(EmblemLayerRole.CORE_GEM, BadgeDetailTier.COMPACT, *mono),
            poly(EmblemLayerRole.CORE_HI, BadgeDetailTier.COLLECTION, *leftHalf(mono)),
            poly(EmblemLayerRole.INNER_CHAMBER, BadgeDetailTier.COMPACT, 50f to 40f, 57f to 52f, 50f to 65f, 43f to 52f),
            poly(EmblemLayerRole.CORE_ACCENT, BadgeDetailTier.COMPACT, 50f to 45f, 54f to 52f, 50f to 59f, 46f to 52f)
        )
    }
}

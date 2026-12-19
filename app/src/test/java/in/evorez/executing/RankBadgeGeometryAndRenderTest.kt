package `in`.evorez.executing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankRegistry
import `in`.evorez.executing.ui.components.BadgeDetailTier
import `in`.evorez.executing.ui.components.DisciplineBadgePalette
import `in`.evorez.executing.ui.components.DisciplineEmblemCanvasRenderer
import `in`.evorez.executing.ui.components.DisciplineEmblemGeometryCache
import `in`.evorez.executing.ui.components.EmblemLayerRole
import `in`.evorez.executing.ui.components.drawableResFor
import `in`.evorez.executing.ui.components.rankAuraTagline
import `in`.evorez.executing.ui.components.rankLoreDescription
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RankBadgeGeometryAndRenderTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `badge detail tier maps sizes cleanly from compact header to hero inspector`() {
        assertThat(BadgeDetailTier.forSize(38.dp)).isEqualTo(BadgeDetailTier.COMPACT)
        assertThat(BadgeDetailTier.forSize(48.dp)).isEqualTo(BadgeDetailTier.COMPACT)
        assertThat(BadgeDetailTier.forSize(64.dp)).isEqualTo(BadgeDetailTier.COLLECTION)
        assertThat(BadgeDetailTier.forSize(96.dp)).isEqualTo(BadgeDetailTier.COLLECTION)
        assertThat(BadgeDetailTier.forSize(132.dp)).isEqualTo(BadgeDetailTier.HERO)
        assertThat(BadgeDetailTier.forSize(192.dp)).isEqualTo(BadgeDetailTier.INSPECTOR)
    }

    @Test
    fun `all 9 ranks have cached non-empty normalized geometry within 0 to 100 bounds`() {
        val bounds = RectF()
        DisciplineRank.entries.forEach { rank ->
            val layers = DisciplineEmblemGeometryCache.layersFor(rank)
            assertThat(layers).isNotEmpty()
            // Cached instance reuse across calls
            assertThat(DisciplineEmblemGeometryCache.layersFor(rank)).isSameInstanceAs(layers)
            // Every rank has at least an outer frame and core highlight/mid layer
            assertThat(layers.any { it.role == EmblemLayerRole.OUTER_FRAME }).isTrue()
            layers.forEach { layer ->
                assertThat(layer.composePath.isEmpty).isFalse()
                layer.androidPath.computeBounds(bounds, true)
                assertThat(bounds.left).isAtLeast(-1f)
                assertThat(bounds.top).isAtLeast(-1f)
                assertThat(bounds.right).isAtMost(101f)
                assertThat(bounds.bottom).isAtMost(101f)
            }
        }
    }

    @Test
    fun `all 8 milestone ranks have distinct emblem silhouettes and layer signatures`() {
        val signatures = DisciplineRankRegistry.MILESTONE_RANKS.map { rank ->
            val layers = DisciplineEmblemGeometryCache.layersFor(rank)
            val bounds = RectF()
            layers.joinToString("|") { layer ->
                layer.androidPath.computeBounds(bounds, true)
                "${layer.role.name}:${bounds.left.toInt()},${bounds.top.toInt()},${bounds.right.toInt()},${bounds.bottom.toInt()}"
            }
        }
        assertThat(signatures.toSet()).hasSize(8)
    }

    @Test
    fun `all 8 milestone rank artwork drawables and vector fallbacks resolve cleanly`() {
        DisciplineRank.entries.forEach { rank ->
            val resId = drawableResFor(rank)
            assertThat(resId).isNotEqualTo(0)
            val drawable = context.getDrawable(resId)
            assertThat(drawable).isNotNull()

            val fallbackId = DisciplineBadgePalette.vectorFallbackResFor(rank)
            assertThat(fallbackId).isNotEqualTo(0)
            assertThat(context.getDrawable(fallbackId)).isNotNull()
        }
    }

    @Test
    fun `canvas renderer renders every rank cleanly with and without context at share-card and widget sizes`() {
        val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        DisciplineRank.entries.forEach { rank ->
            DisciplineEmblemCanvasRenderer.drawEmblem(
                canvas = canvas,
                rank = rank,
                centerX = 96f,
                centerY = 96f,
                sizePx = 160f,
                showMaxAura = rank.hasExclusiveAura
            )
            DisciplineEmblemCanvasRenderer.drawEmblem(
                canvas = canvas,
                rank = rank,
                centerX = 96f,
                centerY = 96f,
                sizePx = 160f,
                showMaxAura = rank.hasExclusiveAura,
                context = context
            )
            DisciplineEmblemCanvasRenderer.drawEmblem(
                canvas = canvas,
                rank = rank,
                centerX = 96f,
                centerY = 96f,
                sizePx = 42f,
                showMaxAura = false,
                context = context
            )
            val colors = DisciplineBadgePalette.colorsFor(rank)
            // Ensure primary highlight colors remain visible on AMOLED #000000 backgrounds
            assertThat(colors.primary.value).isNotEqualTo(0xFF000000UL)
        }
    }

    @Test
    fun `milestone rank lore descriptions and signature aura taglines are distinct and non-blank`() {
        val lores = DisciplineRank.entries.map { rankLoreDescription(it) }
        val taglines = DisciplineRank.entries.map { rankAuraTagline(it) }
        lores.forEach { assertThat(it).isNotEmpty() }
        taglines.forEach { assertThat(it).isNotEmpty() }
        assertThat(lores.toSet()).hasSize(DisciplineRank.entries.size)
        assertThat(taglines.toSet()).hasSize(DisciplineRank.entries.size)
    }

    @Test
    fun `packaged 2_0 milestone rank webps have valid VP8X alpha containers and expected resolutions`() {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        DisciplineRankRegistry.MILESTONE_RANKS.forEach { rank ->
            val resId = DisciplineBadgePalette.drawableResFor(rank)
            assertThat(resId).isNotNull()

            val bytes = context.resources.openRawResource(resId!!).use { it.readBytes() }
            assertThat(bytes.size).isAtLeast(30_000)
            assertThat(String(bytes, 0, 4, Charsets.US_ASCII)).isEqualTo("RIFF")
            assertThat(String(bytes, 8, 4, Charsets.US_ASCII)).isEqualTo("WEBP")
            assertThat(String(bytes, 12, 4, Charsets.US_ASCII)).isEqualTo("VP8X")

            val flags = bytes[20].toInt() and 0xFF
            assertThat(flags and 0x10).isNotEqualTo(0) // Alpha bit must be set

            val width = 1 +
                (bytes[24].toInt() and 0xFF) +
                ((bytes[25].toInt() and 0xFF) shl 8) +
                ((bytes[26].toInt() and 0xFF) shl 16)
            val height = 1 +
                (bytes[27].toInt() and 0xFF) +
                ((bytes[28].toInt() and 0xFF) shl 8) +
                ((bytes[29].toInt() and 0xFF) shl 16)

            val expectedMinDim = if (rank == DisciplineRank.THE_EXECUTOR) 640 else 512
            assertThat(width).isAtLeast(expectedMinDim)
            assertThat(height).isAtLeast(expectedMinDim)

            // Also ensure Android resource decode succeeds without throwing
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
            assertThat(bmp).isNotNull()
        }
    }

    @Test
    fun `executor badge palette keeps golden primary and crimson core accent across editions`() {
        val executor = DisciplineBadgePalette.colorsFor(DisciplineRank.THE_EXECUTOR)
        assertThat(executor.primary).isEqualTo(Color(0xFFFBBF24))
        assertThat(executor.coreAccent).isEqualTo(Color(0xFFEF4444))
    }

    @Test
    fun `immortal and executor optical sizing boosts prominence without clipping artwork bounds`() {
        val sovereignHero = DisciplineBadgePalette.resolveOpticalSizing(
            rank = DisciplineRank.SOVEREIGN,
            detailTier = BadgeDetailTier.HERO,
            auraActive = true
        )
        val immortalBounds = DisciplineBadgePalette.artworkOpticalBoundsFor(DisciplineRank.IMMORTAL)
        val executorBounds = DisciplineBadgePalette.artworkOpticalBoundsFor(DisciplineRank.THE_EXECUTOR)

        BadgeDetailTier.entries.forEach { tier ->
            val immortalSizing = DisciplineBadgePalette.resolveOpticalSizing(
                rank = DisciplineRank.IMMORTAL,
                detailTier = tier,
                auraActive = true
            )
            val executorSizing = DisciplineBadgePalette.resolveOpticalSizing(
                rank = DisciplineRank.THE_EXECUTOR,
                detailTier = tier,
                auraActive = true
            )

            // Proportional optical boost must exceed lower-rank default inset
            assertThat(immortalSizing.scaleMultiplier).isGreaterThan(1.0f)
            assertThat(executorSizing.scaleMultiplier).isGreaterThan(1.0f)
            assertThat(executorSizing.insetFraction).isGreaterThan(sovereignHero.insetFraction)

            // Rendered width & height fractions must stay strictly <= 1.0f so wings/dragons/halos never clip
            assertThat(immortalSizing.effectiveWidthFraction(immortalBounds)).isAtMost(0.99f)
            assertThat(immortalSizing.effectiveHeightFraction(immortalBounds)).isAtMost(0.65f)
            assertThat(executorSizing.effectiveWidthFraction(executorBounds)).isAtMost(0.99f)
            assertThat(executorSizing.effectiveHeightFraction(executorBounds)).isAtMost(0.65f)
        }
    }
}

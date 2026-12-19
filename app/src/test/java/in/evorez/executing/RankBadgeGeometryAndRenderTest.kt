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
    fun `packaged 2_0 milestone rank webps decode with transparent borders and luminous artwork`() {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        DisciplineRankRegistry.MILESTONE_RANKS.forEach { rank ->
            val resId = DisciplineBadgePalette.drawableResFor(rank)
            assertThat(resId).isNotNull()
            val bmp = BitmapFactory.decodeResource(context.resources, resId!!, opts)
            assertThat(bmp).isNotNull()
            val expectedMinDim = if (rank == DisciplineRank.THE_EXECUTOR) 640 else 512
            assertThat(bmp.width).isAtLeast(expectedMinDim)
            assertThat(bmp.height).isAtLeast(expectedMinDim)

            // Corners must be transparent (no opaque square backdrop)
            assertThat((bmp.getPixel(0, 0) ushr 24) and 0xFF).isEqualTo(0)
            assertThat((bmp.getPixel(bmp.width - 1, 0) ushr 24) and 0xFF).isEqualTo(0)
            assertThat((bmp.getPixel(0, bmp.height - 1) ushr 24) and 0xFF).isEqualTo(0)
            assertThat((bmp.getPixel(bmp.width - 1, bmp.height - 1) ushr 24) and 0xFF).isEqualTo(0)

            // Sample opaque interior pixels to ensure high-contrast luminous artwork (never dark/muddy)
            var opaqueCount = 0
            var lumSum = 0.0
            for (y in 0 until bmp.height step 8) {
                for (x in 0 until bmp.width step 8) {
                    val px = bmp.getPixel(x, y)
                    val a = (px ushr 24) and 0xFF
                    if (a >= 180) {
                        val r = (px ushr 16) and 0xFF
                        val g = (px ushr 8) and 0xFF
                        val b = px and 0xFF
                        lumSum += (0.2126 * r + 0.7152 * g + 0.0722 * b)
                        opaqueCount++
                    }
                }
            }
            assertThat(opaqueCount).isGreaterThan(50)
            val avgLum = lumSum / opaqueCount
            assertThat(avgLum).isGreaterThan(85.0)
        }
    }

    @Test
    fun `executor badge palette keeps golden primary and crimson core accent across editions`() {
        val executor = DisciplineBadgePalette.colorsFor(DisciplineRank.THE_EXECUTOR)
        assertThat(executor.primary).isEqualTo(Color(0xFFFBBF24))
        assertThat(executor.coreAccent).isEqualTo(Color(0xFFEF4444))
    }
}

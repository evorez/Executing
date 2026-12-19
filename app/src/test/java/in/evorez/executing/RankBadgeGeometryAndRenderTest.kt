package `in`.evorez.executing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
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
}

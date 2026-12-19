package `in`.evorez.executing.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import `in`.evorez.executing.domain.engine.DisciplineRank
import kotlin.math.roundToInt

/**
 * High-DPI native [android.graphics.Canvas] emblem renderer matching
 * [DisciplineRankBadge] for Achievement Share Cards and Launcher Widgets.
 * Uses the high-resolution transparent WebP crest artwork when [context] is
 * provided, falling back to cached vector geometry otherwise.
 */
object DisciplineEmblemCanvasRenderer {

    private val artBitmapCache = object : LruCache<String, Bitmap>(16) {}

    private fun resolveArtworkBitmap(
        context: Context?,
        rank: DisciplineRank,
        targetPx: Int
    ): Bitmap? {
        if (context == null) return null
        val resId = DisciplineBadgePalette.drawableResFor(rank) ?: return null
        val clampedPx = targetPx.coerceIn(64, 512)
        val key = "${resId}_$clampedPx"
        artBitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        val drawable = ContextCompat.getDrawable(context, resId) ?: return null
        val bmp = Bitmap.createBitmap(clampedPx, clampedPx, Bitmap.Config.ARGB_8888)
        val bmpCanvas = Canvas(bmp)
        drawable.setBounds(0, 0, clampedPx, clampedPx)
        drawable.draw(bmpCanvas)
        artBitmapCache.put(key, bmp)
        return bmp
    }

    fun drawEmblem(
        canvas: Canvas,
        rank: DisciplineRank,
        centerX: Float,
        centerY: Float,
        sizePx: Float,
        showMaxAura: Boolean = rank.hasExclusiveAura,
        context: Context? = null
    ) {
        if (sizePx <= 0f) return
        canvas.save()

        val mat = DisciplineBadgePalette.colorsFor(rank)
        val hiArgb = mat.highlight.toArgb()
        val midArgb = if (rank == DisciplineRank.IMMORTAL) 0xFF1E293B.toInt() else mat.primary.toArgb()
        val darkArgb = if (rank == DisciplineRank.THE_EXECUTOR) 0xFF78350F.toInt() else mat.secondary.toArgb()
        val chamberArgb = mat.chamberBg.toArgb()
        val accentArgb = mat.coreAccent.toArgb()
        val gemArgb = when (rank) {
            DisciplineRank.VANGUARD -> 0xFF60A5FA.toInt()
            DisciplineRank.IMMORTAL -> 0xFF10B981.toInt()
            DisciplineRank.THE_EXECUTOR -> 0xFFF59E0B.toInt()
            else -> mat.primary.toArgb()
        }

        if (showMaxAura && rank.hasExclusiveAura) {
            val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    centerX,
                    centerY,
                    sizePx * 0.52f,
                    intArrayOf(0x6EFBBF24, 0x33090B10, 0x00000000),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(centerX, centerY, sizePx * 0.52f, auraPaint)

            val ringRect = RectF(
                centerX - sizePx * 0.46f,
                centerY - sizePx * 0.46f,
                centerX + sizePx * 0.46f,
                centerY + sizePx * 0.46f
            )
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.025f).coerceAtLeast(2f)
                strokeCap = Paint.Cap.ROUND
            }
            arcPaint.color = 0xD9FBBF24.toInt()
            canvas.drawArc(ringRect, 14f, 70f, false, arcPaint)
            arcPaint.color = 0xE0F8FAFC.toInt()
            canvas.drawArc(ringRect, 134f, 70f, false, arcPaint)
            arcPaint.color = 0xCCF59E0B.toInt()
            canvas.drawArc(ringRect, 254f, 70f, false, arcPaint)
        } else if (rank != DisciplineRank.UNRANKED) {
            val glowColor = mat.auraGlow.toArgb()
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    centerX,
                    centerY,
                    sizePx * 0.48f,
                    intArrayOf(glowColor, 0x00000000),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(centerX, centerY, sizePx * 0.48f, glowPaint)
        }

        val inset = if (showMaxAura && rank.hasExclusiveAura) sizePx * 0.08f else sizePx * 0.02f
        val left = centerX - sizePx / 2f + inset
        val top = centerY - sizePx / 2f + inset
        val dim = sizePx - inset * 2f

        val artworkBitmap = resolveArtworkBitmap(context, rank, dim.roundToInt())
        if (artworkBitmap != null) {
            val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val destRect = RectF(left, top, left + dim, top + dim)
            canvas.drawBitmap(artworkBitmap, null, destRect, artPaint)
            canvas.restore()
            return
        }

        val scale = dim / 100f

        canvas.translate(left, top)
        canvas.scale(scale, scale)

        val detailTier = when {
            sizePx < 120f -> BadgeDetailTier.COMPACT
            sizePx < 240f -> BadgeDetailTier.COLLECTION
            else -> BadgeDetailTier.HERO
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val frameShader = LinearGradient(
            10f, 8f, 90f, 92f,
            intArrayOf(hiArgb, midArgb, darkArgb),
            null,
            Shader.TileMode.CLAMP
        )

        val layers = DisciplineEmblemGeometryCache.layersFor(rank)
        for (layer in layers) {
            if (layer.minTier.ordinal > detailTier.ordinal) continue
            when (layer.role) {
                EmblemLayerRole.WING_HI -> {
                    fillPaint.shader = null
                    fillPaint.color = hiArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.WING_MID -> {
                    fillPaint.shader = null
                    fillPaint.color = midArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.WING_DARK -> {
                    fillPaint.shader = null
                    fillPaint.color = darkArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.WING_ACCENT -> {
                    fillPaint.shader = null
                    fillPaint.color = accentArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.CROWN_MAIN -> {
                    fillPaint.shader = frameShader
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.CROWN_ACCENT -> {
                    fillPaint.shader = null
                    fillPaint.color = accentArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.OUTER_FRAME -> {
                    fillPaint.shader = frameShader
                    canvas.drawPath(layer.androidPath, fillPaint)
                    strokePaint.color = (hiArgb and 0x00FFFFFF) or 0xD8000000.toInt()
                    strokePaint.strokeWidth = 1.5f
                    canvas.drawPath(layer.androidPath, strokePaint)
                }
                EmblemLayerRole.OUTER_LEFT_BEVEL -> {
                    fillPaint.shader = null
                    fillPaint.color = 0x28FFFFFF
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.INNER_CHAMBER -> {
                    fillPaint.shader = null
                    fillPaint.color = chamberArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                    strokePaint.color = darkArgb
                    strokePaint.strokeWidth = 1.4f
                    canvas.drawPath(layer.androidPath, strokePaint)
                }
                EmblemLayerRole.INNER_LEFT_BEVEL -> {
                    fillPaint.shader = null
                    fillPaint.color = (hiArgb and 0x00FFFFFF) or 0x1A000000
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.CORE_HI -> {
                    fillPaint.shader = null
                    fillPaint.color = hiArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.CORE_MID -> {
                    fillPaint.shader = null
                    fillPaint.color = midArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.CORE_DARK -> {
                    fillPaint.shader = null
                    fillPaint.color = darkArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.CORE_GEM -> {
                    fillPaint.shader = null
                    fillPaint.color = gemArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.CORE_ACCENT -> {
                    fillPaint.shader = null
                    fillPaint.color = accentArgb
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
                EmblemLayerRole.DETAIL_HIGHLIGHT -> {
                    fillPaint.shader = null
                    fillPaint.color = 0x5CFFFFFF
                    canvas.drawPath(layer.androidPath, fillPaint)
                }
            }
        }

        if (rank != DisciplineRank.UNRANKED && detailTier >= BadgeDetailTier.COLLECTION) {
            fillPaint.shader = null
            fillPaint.color = 0xE0FFFFFF.toInt()
            canvas.drawCircle(46.2f, 44.5f, 1.8f, fillPaint)
        }

        canvas.restore()
    }
}

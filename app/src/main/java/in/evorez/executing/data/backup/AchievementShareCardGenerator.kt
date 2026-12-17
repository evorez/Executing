package `in`.evorez.executing.data.backup

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.ui.components.DisciplineEmblemCanvasRenderer
import java.io.File
import java.io.FileOutputStream

enum class ShareCardFormat(
    val widthPx: Int,
    val heightPx: Int,
    val label: String,
    val dimensionsLabel: String
) {
    STORY(
        widthPx = 1080,
        heightPx = 1920,
        label = "Story (9:16)",
        dimensionsLabel = "1080 × 1920"
    ),
    SQUARE(
        widthPx = 1080,
        heightPx = 1080,
        label = "Square (1:1)",
        dimensionsLabel = "1080 × 1080"
    )
}

/**
 * Privacy-safe achievement share card payload.
 * Intentionally excludes habit titles, tasks, journals, personal trackers, and private profile details.
 */
data class AchievementShareCardData(
    val rank: DisciplineRank,
    val currentStreakDays: Int,
    val genuineQualifyingDays: Int,
    val bestGenuineStreakDays: Int,
    val showMaxAura: Boolean,
    val includeStreakNumbers: Boolean = true
)

object AchievementShareCardGenerator {

    fun renderBitmap(
        data: AchievementShareCardData,
        format: ShareCardFormat,
        scaleDivisor: Int = 1
    ): Bitmap {
        val w = (format.widthPx / scaleDivisor).coerceAtLeast(270)
        val h = (format.heightPx / scaleDivisor).coerceAtLeast(270)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val sx = w / format.widthPx.toFloat()
        val sy = h / format.heightPx.toFloat()
        canvas.scale(sx, sy)
        drawCard(canvas, data, format.widthPx.toFloat(), format.heightPx.toFloat(), format)
        return bitmap
    }

    fun generatePngShareUri(
        context: Context,
        data: AchievementShareCardData,
        format: ShareCardFormat
    ): Uri {
        val bitmap = renderBitmap(data = data, format = format, scaleDivisor = 1)
        return try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val slug = data.rank.id.lowercase()
            val fmt = format.name.lowercase()
            val file = File(dir, "executing_rank_${slug}_${fmt}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            bitmap.recycle()
        }
    }

    fun buildSystemShareIntent(uri: Uri, rank: DisciplineRank): Intent {
        val summary = if (rank == DisciplineRank.UNRANKED) {
            "Executing discipline progress"
        } else {
            "Unlocked Rank ${rank.romanNumeral} · ${rank.title} (${rank.requiredDays}-day genuine milestone) in Executing."
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share Achievement Card")
    }

    private fun drawCard(
        canvas: Canvas,
        data: AchievementShareCardData,
        w: Float,
        h: Float,
        format: ShareCardFormat
    ) {
        val isStory = format == ShareCardFormat.STORY
        val accentHex = rankPrimaryHex(data.rank)
        val highlightHex = rankHighlightHex(data.rank)

        // Base obsidian canvas with subtle atmospheric gradient
        canvas.drawColor(Color.parseColor("#080A0F"))
        val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                if (isStory) h * 0.36f else h * 0.34f,
                w * 0.72f,
                intArrayOf(
                    Color.argb(46, Color.red(accentHex), Color.green(accentHex), Color.blue(accentHex)),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, ambientPaint)

        // Outer editorial frame
        val margin = 56f
        val frameRect = RectF(margin, margin, w - margin, h - margin)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, margin, w, h - margin,
                intArrayOf(Color.parseColor("#11151E"), Color.parseColor("#0B0E14")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(frameRect, 48f, 48f, framePaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(120, Color.red(highlightHex), Color.green(highlightHex), Color.blue(highlightHex))
        }
        canvas.drawRoundRect(frameRect, 48f, 48f, borderPaint)

        // Top Wordmark: EXECUTING (with crimson X)
        val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.22f
        }
        val xPaint = Paint(wordPaint).apply {
            color = Color.parseColor("#F34C55")
        }
        val topY = if (isStory) 168f else 132f
        val eWidth = wordPaint.measureText("E")
        val xWidth = xPaint.measureText("X")
        val tailWidth = wordPaint.measureText("ECUTING")
        val totalWordW = eWidth + xWidth + tailWidth
        var cursorX = (w - totalWordW) / 2f
        canvas.drawText("E", cursorX, topY, wordPaint); cursorX += eWidth
        canvas.drawText("X", cursorX, topY, xPaint); cursorX += xWidth
        canvas.drawText("ECUTING", cursorX, topY, wordPaint)

        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.18f
        }
        canvas.drawText(
            "DISCIPLINE MILESTONE RECORD",
            w / 2f,
            topY + 46f,
            subHeaderPaint
        )

        // High-DPI Native Vector Emblem
        val emblemCenterY = if (isStory) h * 0.37f else h * 0.38f
        val emblemSize = if (isStory) 450f else 330f
        DisciplineEmblemCanvasRenderer.drawEmblem(
            canvas = canvas,
            rank = data.rank,
            centerX = w / 2f,
            centerY = emblemCenterY,
            sizePx = emblemSize,
            showMaxAura = data.showMaxAura && data.rank.hasExclusiveAura
        )

        // Rank Title & Milestone
        val titleY = emblemCenterY + emblemSize * 0.62f
        val rankTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = if (isStory) 66f else 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        val rankHeading = if (data.rank == DisciplineRank.UNRANKED) {
            "UNRANKED"
        } else {
            "RANK ${data.rank.romanNumeral} · ${data.rank.title}"
        }
        canvas.drawText(rankHeading, w / 2f, titleY, rankTitlePaint)

        val badgeSubtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = highlightHex
            textSize = if (isStory) 30f else 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val milestoneLine = if (data.rank == DisciplineRank.UNRANKED) {
            "Building Genuine Execution Streak"
        } else {
            "${data.rank.badgeTitle} · ${data.rank.requiredDays}-Day Genuine Milestone"
        }
        canvas.drawText(milestoneLine, w / 2f, titleY + 50f, badgeSubtitlePaint)

        // Optional Streak Metrics Trio (strictly numeric, zero personal tasks/habits)
        if (data.includeStreakNumbers) {
            val statsTop = if (isStory) titleY + 130f else titleY + 95f
            val boxH = if (isStory) 196f else 156f
            val boxW = (w - margin * 2f - 88f - 32f) / 3f
            val startX = margin + 44f
            val metrics = listOf(
                "${data.currentStreakDays}d" to "EXECUTION STREAK",
                "${data.genuineQualifyingDays}d" to "GENUINE DAYS",
                "${data.bestGenuineStreakDays}d" to "BEST GENUINE"
            )
            metrics.forEachIndexed { idx, (value, label) ->
                val left = startX + idx * (boxW + 16f)
                val rect = RectF(left, statsTop, left + boxW, statsTop + boxH)
                val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#161C27")
                }
                val cellBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = Color.parseColor("#283244")
                }
                canvas.drawRoundRect(rect, 24f, 24f, cellPaint)
                canvas.drawRoundRect(rect, 24f, 24f, cellBorder)

                val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F8FAFC")
                    textSize = if (isStory) 50f else 42f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#94A3B8")
                    textSize = 18f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.08f
                }
                val cx = rect.centerX()
                canvas.drawText(value, cx, rect.centerY() - 2f, valPaint)
                canvas.drawText(label, cx, rect.centerY() + 36f, lblPaint)
            }
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "Less intention. More execution.  ·  Offline Local Record",
            w / 2f,
            h - margin - 48f,
            footerPaint
        )
    }

    private fun rankPrimaryHex(rank: DisciplineRank): Int = when (rank) {
        DisciplineRank.UNRANKED -> Color.parseColor("#64748B")
        DisciplineRank.INITIATE -> Color.parseColor("#94A3B8")
        DisciplineRank.DISCIPLINED -> Color.parseColor("#CD7F32")
        DisciplineRank.VANGUARD -> Color.parseColor("#CBD5E1")
        DisciplineRank.ELITE -> Color.parseColor("#F59E0B")
        DisciplineRank.ASCENDANT -> Color.parseColor("#A855F7")
        DisciplineRank.SOVEREIGN -> Color.parseColor("#3B82F6")
        DisciplineRank.IMMORTAL -> Color.parseColor("#10B981")
        DisciplineRank.THE_EXECUTOR -> Color.parseColor("#FBBF24")
    }

    private fun rankHighlightHex(rank: DisciplineRank): Int = when (rank) {
        DisciplineRank.UNRANKED -> Color.parseColor("#94A3B8")
        DisciplineRank.INITIATE -> Color.parseColor("#E2E8F0")
        DisciplineRank.DISCIPLINED -> Color.parseColor("#F6C68E")
        DisciplineRank.VANGUARD -> Color.parseColor("#F8FAFC")
        DisciplineRank.ELITE -> Color.parseColor("#FEF08A")
        DisciplineRank.ASCENDANT -> Color.parseColor("#E9D5FF")
        DisciplineRank.SOVEREIGN -> Color.parseColor("#93C5FD")
        DisciplineRank.IMMORTAL -> Color.parseColor("#A7F3D0")
        DisciplineRank.THE_EXECUTOR -> Color.parseColor("#FEF3C7")
    }
}

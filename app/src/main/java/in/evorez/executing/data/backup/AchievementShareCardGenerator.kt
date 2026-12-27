package `in`.evorez.executing.data.backup

import android.content.ClipData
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
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.DisciplineEmblemCanvasRenderer
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    val includeStreakNumbers: Boolean = true,
    val unlockedDateIso: String? = null,
    val edition: AppEdition = AppEdition.CLASSIC
)

private data class EditionSharePalette(
    val label: String,
    val canvasBg: Int,
    val cardTop: Int,
    val cardBottom: Int,
    val cellBg: Int,
    val cellBorder: Int,
    val borderTint: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val mutedText: Int,
    val brandAccent: Int
)

object AchievementShareCardGenerator {

    private const val SHARE_FILE_PREFIX = "executing_rank_"
    private const val MAX_SHARE_FILE_AGE_MS = 24L * 60L * 60L * 1000L
    private const val KEEP_NEWEST_SHARE_FILES = 5

    fun canShareAsEarned(
        rank: DisciplineRank,
        unlockedRanks: Set<DisciplineRank>
    ): Boolean = rank != DisciplineRank.UNRANKED && rank in unlockedRanks

    fun renderBitmap(
        data: AchievementShareCardData,
        format: ShareCardFormat,
        scaleDivisor: Int = 1,
        context: Context? = null
    ): Bitmap {
        val w = (format.widthPx / scaleDivisor).coerceAtLeast(270)
        val h = (format.heightPx / scaleDivisor).coerceAtLeast(270)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val sx = w / format.widthPx.toFloat()
        val sy = h / format.heightPx.toFloat()
        canvas.scale(sx, sy)
        drawCard(canvas, data, format.widthPx.toFloat(), format.heightPx.toFloat(), format, context)
        return bitmap
    }

    fun generatePngShareUri(
        context: Context,
        data: AchievementShareCardData,
        format: ShareCardFormat
    ): Uri {
        require(data.rank != DisciplineRank.UNRANKED) {
            "Locked or unranked badges cannot be shared as earned achievement cards."
        }
        val bitmap = renderBitmap(data = data, format = format, scaleDivisor = 1, context = context)
        return try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val slug = data.rank.id.lowercase()
            val fmt = format.name.lowercase()
            val file = File(dir, "${SHARE_FILE_PREFIX}${slug}_${fmt}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            cleanupOldShareCards(
                dir = dir,
                keepFile = file,
                nowMillis = System.currentTimeMillis()
            )
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            bitmap.recycle()
        }
    }

    fun cleanupOldShareCards(
        dir: File,
        keepFile: File? = null,
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = MAX_SHARE_FILE_AGE_MS,
        keepNewest: Int = KEEP_NEWEST_SHARE_FILES
    ): Int {
        if (!dir.exists() || !dir.isDirectory) return 0
        val candidates = dir.listFiles { f ->
            f.isFile && f.name.startsWith(SHARE_FILE_PREFIX) && f.name.endsWith(".png")
        }?.sortedByDescending { it.lastModified() }.orEmpty()

        var deleted = 0
        candidates.forEachIndexed { index, candidate ->
            if (keepFile != null && candidate.absolutePath == keepFile.absolutePath) return@forEachIndexed
            val isStale = (nowMillis - candidate.lastModified()) > maxAgeMillis
            val exceedsCap = index >= keepNewest
            if (isStale || exceedsCap) {
                if (candidate.delete()) deleted++
            }
        }
        return deleted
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
            clipData = ClipData.newRawUri("Executing Achievement Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share Achievement Card").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawCard(
        canvas: Canvas,
        data: AchievementShareCardData,
        w: Float,
        h: Float,
        format: ShareCardFormat,
        context: Context? = null
    ) {
        val isStory = format == ShareCardFormat.STORY
        val accentHex = rankPrimaryHex(data.rank)
        val highlightHex = rankHighlightHex(data.rank)
        val editionPalette = paletteForEdition(data.edition, accentHex, highlightHex)

        // Edition-aware canvas backdrop & atmospheric glow
        canvas.drawColor(editionPalette.canvasBg)
        val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                if (isStory) h * 0.36f else h * 0.34f,
                w * 0.78f,
                intArrayOf(
                    Color.argb(56, Color.red(accentHex), Color.green(accentHex), Color.blue(accentHex)),
                    Color.argb(28, Color.red(editionPalette.brandAccent), Color.green(editionPalette.brandAccent), Color.blue(editionPalette.brandAccent)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, ambientPaint)

        // Outer editorial frame styled to active edition
        val margin = 56f
        val frameCorner = when (data.edition) {
            AppEdition.MOCHI -> 64f
            AppEdition.NEON -> 28f
            else -> 48f
        }
        val frameRect = RectF(margin, margin, w - margin, h - margin)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, margin, w, h - margin,
                intArrayOf(editionPalette.cardTop, editionPalette.cardBottom),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(frameRect, frameCorner, frameCorner, framePaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(
                margin, margin, w - margin, h - margin,
                intArrayOf(editionPalette.borderTint, highlightHex, editionPalette.brandAccent),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(frameRect, frameCorner, frameCorner, borderPaint)

        // Top Wordmark: EXECUTING (with crimson/edition-accented X)
        val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = editionPalette.primaryText
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.22f
        }
        val xPaint = Paint(wordPaint).apply {
            color = editionPalette.brandAccent
        }
        val topY = if (isStory) 162f else 128f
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
            textSize = 23f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.18f
        }
        canvas.drawText(
            "DISCIPLINE MILESTONE · ${editionPalette.label}",
            w / 2f,
            topY + 46f,
            subHeaderPaint
        )

        // High-DPI Native Vector Emblem matching DisciplineRankBadge
        val emblemCenterY = if (isStory) h * 0.365f else h * 0.37f
        val emblemSize = if (isStory) 440f else 310f
        DisciplineEmblemCanvasRenderer.drawEmblem(
            canvas = canvas,
            rank = data.rank,
            centerX = w / 2f,
            centerY = emblemCenterY,
            sizePx = emblemSize,
            showMaxAura = data.showMaxAura && data.rank.hasExclusiveAura,
            context = context
        )

        // Rank Title & Milestone
        val titleY = emblemCenterY + emblemSize * 0.61f
        val rankTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = editionPalette.primaryText
            textSize = if (isStory) 64f else 52f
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
            textSize = if (isStory) 29f else 25f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val milestoneLine = if (data.rank == DisciplineRank.UNRANKED) {
            "Building Genuine Execution Streak"
        } else {
            "${data.rank.badgeTitle} · ${data.rank.requiredDays}-Day Genuine Milestone"
        }
        canvas.drawText(milestoneLine, w / 2f, titleY + 48f, badgeSubtitlePaint)

        // Earned Date pill (when available)
        val formattedDate = formatEarnedDate(data.unlockedDateIso)
        var afterDateY = titleY + 62f
        if (formattedDate != null) {
            val dateText = "EARNED ON $formattedDate"
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = editionPalette.secondaryText
                textSize = if (isStory) 24f else 21f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.12f
            }
            val pillW = datePaint.measureText(dateText) + 56f
            val pillH = if (isStory) 48f else 42f
            val pillTop = titleY + 72f
            val pillRect = RectF(w / 2f - pillW / 2f, pillTop, w / 2f + pillW / 2f, pillTop + pillH)
            canvas.drawRoundRect(
                pillRect,
                pillH / 2f,
                pillH / 2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = editionPalette.cellBg }
            )
            canvas.drawRoundRect(
                pillRect,
                pillH / 2f,
                pillH / 2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = editionPalette.cellBorder
                }
            )
            canvas.drawText(dateText, w / 2f, pillTop + pillH * 0.66f, datePaint)
            afterDateY = pillTop + pillH + 14f
        }

        // Optional Streak Metrics Trio (strictly numeric, zero personal tasks/habits)
        if (data.includeStreakNumbers) {
            val statsTop = if (isStory) afterDateY + 34f else afterDateY + 18f
            val boxH = if (isStory) 186f else 140f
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
                    color = editionPalette.cellBg
                }
                val cellBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = editionPalette.cellBorder
                }
                canvas.drawRoundRect(rect, 24f, 24f, cellPaint)
                canvas.drawRoundRect(rect, 24f, 24f, cellBorder)

                val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = editionPalette.primaryText
                    textSize = if (isStory) 48f else 38f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = editionPalette.secondaryText
                    textSize = 17f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.08f
                }
                val cx = rect.centerX()
                canvas.drawText(value, cx, rect.centerY() - 2f, valPaint)
                canvas.drawText(label, cx, rect.centerY() + 34f, lblPaint)
            }
        }

        // Brand Footer: Motto + EVOREZ LABS signature
        val mottoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = editionPalette.secondaryText
            textSize = if (isStory) 25f else 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = editionPalette.mutedText
            textSize = if (isStory) 21f else 19f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.22f
        }
        val footerBottom = h - margin - 42f
        canvas.drawText(
            "Less intention. More execution.",
            w / 2f,
            footerBottom - 36f,
            mottoPaint
        )
        canvas.drawText(
            "EVOREZ LABS  ·  EXECUTING",
            w / 2f,
            footerBottom,
            sigPaint
        )
    }

    private fun formatEarnedDate(iso: String?): String? {
        val raw = iso?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return runCatching {
            LocalDate.parse(raw)
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
                .uppercase(Locale.US)
        }.getOrElse { raw.uppercase(Locale.US) }
    }

    private fun paletteForEdition(
        edition: AppEdition,
        rankAccent: Int,
        rankHighlight: Int
    ): EditionSharePalette = when (edition) {
        AppEdition.CLASSIC -> EditionSharePalette(
            label = "CLASSIC EDITION",
            canvasBg = Color.parseColor("#080A0F"),
            cardTop = Color.parseColor("#11151E"),
            cardBottom = Color.parseColor("#0B0E14"),
            cellBg = Color.parseColor("#161C27"),
            cellBorder = Color.parseColor("#283244"),
            borderTint = Color.argb(140, Color.red(rankHighlight), Color.green(rankHighlight), Color.blue(rankHighlight)),
            primaryText = Color.parseColor("#F8FAFC"),
            secondaryText = Color.parseColor("#94A3B8"),
            mutedText = Color.parseColor("#64748B"),
            brandAccent = Color.parseColor("#F34C55")
        )
        AppEdition.VERTEX -> EditionSharePalette(
            label = "VERTEX EDITION",
            canvasBg = Color.parseColor("#070B14"),
            cardTop = Color.parseColor("#10192D"),
            cardBottom = Color.parseColor("#0A101E"),
            cellBg = Color.parseColor("#15223B"),
            cellBorder = Color.parseColor("#2D436E"),
            borderTint = Color.parseColor("#60A5FA"),
            primaryText = Color.parseColor("#F8FAFC"),
            secondaryText = Color.parseColor("#93C5FD"),
            mutedText = Color.parseColor("#64748B"),
            brandAccent = Color.parseColor("#3B82F6")
        )
        AppEdition.NEON -> EditionSharePalette(
            label = "NEON EDITION",
            canvasBg = Color.parseColor("#05070D"),
            cardTop = Color.parseColor("#0B1020"),
            cardBottom = Color.parseColor("#140B24"),
            cellBg = Color.parseColor("#11182C"),
            cellBorder = Color.parseColor("#22D3EE"),
            borderTint = Color.parseColor("#22D3EE"),
            primaryText = Color.parseColor("#F8FAFC"),
            secondaryText = Color.parseColor("#A5F3FC"),
            mutedText = Color.parseColor("#E879F9"),
            brandAccent = Color.parseColor("#00F0FF")
        )
        AppEdition.LUMINA -> EditionSharePalette(
            label = "LUMINA EDITION",
            canvasBg = Color.parseColor("#0D0B14"),
            cardTop = Color.parseColor("#181326"),
            cardBottom = Color.parseColor("#100D1B"),
            cellBg = Color.parseColor("#221C35"),
            cellBorder = Color.parseColor("#4C3D75"),
            borderTint = Color.parseColor("#A78BFA"),
            primaryText = Color.parseColor("#F5F3FF"),
            secondaryText = Color.parseColor("#C4B5FD"),
            mutedText = Color.parseColor("#8B5CF6"),
            brandAccent = Color.parseColor("#A78BFA")
        )
        AppEdition.MOCHI -> EditionSharePalette(
            label = "MOCHI EDITION",
            canvasBg = Color.parseColor("#141118"),
            cardTop = Color.parseColor("#231D28"),
            cardBottom = Color.parseColor("#19141E"),
            cellBg = Color.parseColor("#2D2534"),
            cellBorder = Color.parseColor("#4D3E59"),
            borderTint = Color.parseColor("#FDBA74"),
            primaryText = Color.parseColor("#FFF7ED"),
            secondaryText = Color.parseColor("#FDBA74"),
            mutedText = Color.parseColor("#F97316"),
            brandAccent = Color.parseColor("#FB923C")
        )
        AppEdition.AURA -> EditionSharePalette(
            label = "AURA EDITION",
            canvasBg = Color.parseColor("#0B0C10"),
            cardTop = Color.parseColor("#191612"),
            cardBottom = Color.parseColor("#0E0E12"),
            cellBg = Color.parseColor("#231E18"),
            cellBorder = Color.parseColor("#574630"),
            borderTint = rankAccent,
            primaryText = Color.parseColor("#FFFBEB"),
            secondaryText = Color.parseColor("#FDE68A"),
            mutedText = Color.parseColor("#F59E0B"),
            brandAccent = Color.parseColor("#F59E0B")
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

package `in`.evorez.executing.platform.journal

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.domain.model.DiaryCoverCatalog
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiarySketchTool
import `in`.evorez.executing.domain.model.DiaryStroke
import `in`.evorez.executing.domain.model.DiaryWeatherOption
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

enum class DiaryPdfThemeMode(val label: String) {
    NOTEBOOK_STYLE("Notebook Stationery"),
    PRINTABLE_INK_SAVING("Printable (Clean White)")
}

data class DiaryExportResult(
    val file: File,
    val contentUri: Uri,
    val mimeType: String,
    val pageCount: Int
)

/**
 * Bounded-memory exporter for Digital Diary:
 * - Notebook-style PDF & Printable ink-saving PDF via Android PdfDocument
 * - Line-by-line pagination (no clipped long paragraphs), optional Table of Contents, sketches & bounded photos
 * - Clean Plain-Text / Preserved Markdown export
 * - Single-page PNG snapshot export
 */
object DiaryExportEngine {

    private const val PAGE_W = 595 // A4 @ 72dpi
    private const val PAGE_H = 842
    private const val MARGIN_X = 48
    private const val MARGIN_TOP = 56
    private const val MARGIN_BOTTOM = 54
    private const val STALE_EXPORT_AGE_MS = 24L * 60L * 60L * 1000L

    fun parseAppearance(raw: String): DiaryNotebookAppearance {
        if (raw.isBlank() || raw == "{}") return DiaryNotebookAppearance()
        return runCatching {
            Json { ignoreUnknownKeys = true }.decodeFromString<DiaryNotebookAppearance>(raw)
        }.getOrDefault(DiaryNotebookAppearance())
    }

    private fun prepareExportDir(context: Context): File {
        val dir = File(context.cacheDir, "diary_exports").apply { if (!exists()) mkdirs() }
        val cutoff = System.currentTimeMillis() - STALE_EXPORT_AGE_MS
        dir.listFiles()?.forEach { child ->
            if (child.isFile && child.lastModified() < cutoff) {
                runCatching { child.delete() }
            }
        }
        return dir
    }

    fun exportNotebookPdf(
        context: Context,
        notebook: DiaryNotebookEntity,
        entries: List<JournalEntryEntity>,
        metaByEntryId: Map<Long, DiaryEntryMetaEntity>,
        attachmentsByEntryId: Map<Long, List<DiaryAttachmentEntity>>,
        sketchesByEntryId: Map<Long, List<DiarySketchEntity>> = emptyMap(),
        themeMode: DiaryPdfThemeMode = DiaryPdfThemeMode.NOTEBOOK_STYLE,
        includePhotos: Boolean = true,
        includeSketches: Boolean = true,
        includeMoodAndWeather: Boolean = true,
        includeTableOfContents: Boolean = true,
        startDateIso: String? = null,
        endDateIso: String? = null
    ): DiaryExportResult {
        val appearance = parseAppearance(notebook.appearanceJson)
        val coverSpec = DiaryCoverCatalog.findById(notebook.coverId)
        val isPrintable = themeMode == DiaryPdfThemeMode.PRINTABLE_INK_SAVING

        val paperBg = if (isPrintable) Color.WHITE else appearance.effectivePaperHex().toInt()
        val inkColor = if (isPrintable) 0xFF1A1A1A.toInt() else appearance.inkColorHex.toInt()
        val lineColor = if (isPrintable) 0xFFD9DEE6.toInt() else appearance.effectiveLineHex().toInt()

        val filteredEntries = entries
            .filter { e ->
                (startDateIso == null || e.dateIso >= startDateIso) &&
                    (endDateIso == null || e.dateIso <= endDateIso)
            }
            .sortedBy { it.dateIso }

        val pdf = PdfDocument()
        var pageNumber = 1

        try {
            // 1. Cover / Title Page
            run {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create()
                val page = pdf.startPage(pageInfo)
                val c = page.canvas
                if (isPrintable) {
                    c.drawColor(Color.WHITE)
                } else {
                    c.drawColor(coverSpec.baseColorHex.toInt())
                }
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isPrintable) Color.BLACK else coverSpec.titleColorHex.toInt()
                    textSize = 28f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isPrintable) Color.DKGRAY else coverSpec.foilHex.toInt()
                    textSize = 14f
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(notebook.title, PAGE_W / 2f, PAGE_H * 0.42f, titlePaint)
                if (notebook.subtitle.isNotBlank()) {
                    c.drawText(notebook.subtitle, PAGE_W / 2f, PAGE_H * 0.47f, subPaint)
                }
                c.drawText("${filteredEntries.size} Entries • Exported from EXECUTING", PAGE_W / 2f, PAGE_H * 0.85f, subPaint)
                pdf.finishPage(page)
            }

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = 12.5f
                typeface = Typeface.SERIF
            }
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = 15f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GRAY
                textSize = 10.5f
            }
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = lineColor
                strokeWidth = 0.8f
            }

            val contentWidth = PAGE_W - MARGIN_X * 2
            val maxBottomY = PAGE_H - MARGIN_BOTTOM

            // 2. Optional Table of Contents (bounded to entries list)
            if (includeTableOfContents && filteredEntries.isNotEmpty()) {
                var tocPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create())
                var tocCanvas = tocPage.canvas
                drawPaperBackground(tocCanvas, paperBg, rulePaint, isPrintable)
                var tocY = MARGIN_TOP.toFloat()
                tocCanvas.drawText("Table of Contents", MARGIN_X.toFloat(), tocY, headerPaint)
                tocY += 24f
                filteredEntries.forEachIndexed { idx, e ->
                    if (tocY > maxBottomY - 18f) {
                        drawPageFooter(tocCanvas, pageNumber - 1, metaPaint)
                        pdf.finishPage(tocPage)
                        tocPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create())
                        tocCanvas = tocPage.canvas
                        drawPaperBackground(tocCanvas, paperBg, rulePaint, isPrintable)
                        tocY = MARGIN_TOP.toFloat()
                    }
                    val label = "${idx + 1}. ${e.dateIso} — ${e.title.ifBlank { "Untitled Entry" }}".take(68)
                    tocCanvas.drawText(label, MARGIN_X.toFloat(), tocY, bodyPaint)
                    tocY += 18f
                }
                drawPageFooter(tocCanvas, pageNumber - 1, metaPaint)
                pdf.finishPage(tocPage)
            }

            // 3. Entry Pages with line-by-line StaticLayout wrapping
            filteredEntries.forEach { entry ->
                val meta = metaByEntryId[entry.id]
                val weather = DiaryWeatherOption.fromCode(meta?.weatherCode)

                var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create())
                var c = page.canvas
                drawPaperBackground(c, paperBg, rulePaint, isPrintable)

                var cursorY = MARGIN_TOP.toFloat()
                val headerText = buildString {
                    append(entry.dateIso)
                    if (includeMoodAndWeather && weather != DiaryWeatherOption.NONE) append("  •  ${weather.label}")
                    if (includeMoodAndWeather && entry.moodLevel != null) append("  •  Mood ${entry.moodLevel}/5")
                }
                c.drawText(headerText, MARGIN_X.toFloat(), cursorY, metaPaint)
                cursorY += 20f

                if (entry.title.isNotBlank()) {
                    c.drawText(entry.title, MARGIN_X.toFloat(), cursorY, headerPaint)
                    cursorY += 22f
                }

                val paragraphs = entry.content.split('\n')
                for (para in paragraphs) {
                    val lineText = para.ifEmpty { " " }
                    val layout = StaticLayout.Builder
                        .obtain(lineText, 0, lineText.length, bodyPaint, contentWidth)
                        .setLineSpacing(4f, 1.15f)
                        .build()

                    for (lineIdx in 0 until layout.lineCount) {
                        val lineTop = layout.getLineTop(lineIdx)
                        val lineBottom = layout.getLineBottom(lineIdx)
                        val lineH = (lineBottom - lineTop).toFloat().coerceAtLeast(14f)
                        if (cursorY + lineH > maxBottomY) {
                            drawPageFooter(c, pageNumber - 1, metaPaint)
                            pdf.finishPage(page)
                            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create())
                            c = page.canvas
                            drawPaperBackground(c, paperBg, rulePaint, isPrintable)
                            cursorY = MARGIN_TOP.toFloat()
                        }
                        val seg = lineText.substring(layout.getLineStart(lineIdx), layout.getLineEnd(lineIdx))
                        val baseline = cursorY + (layout.getLineBaseline(lineIdx) - lineTop)
                        c.drawText(seg, MARGIN_X.toFloat(), baseline, bodyPaint)
                        cursorY += lineH
                    }
                    cursorY += 4f
                }

                // Embedded Sketches
                if (includeSketches) {
                    val sketches = sketchesByEntryId[entry.id].orEmpty()
                    for (sk in sketches) {
                        val strokes = runCatching {
                            Json { ignoreUnknownKeys = true }.decodeFromString<List<DiaryStroke>>(sk.strokesJson)
                        }.getOrDefault(emptyList())
                        if (strokes.isEmpty()) continue
                        val boxW = 240f
                        val boxH = 180f
                        if (cursorY + boxH + 16f > maxBottomY) {
                            drawPageFooter(c, pageNumber - 1, metaPaint)
                            pdf.finishPage(page)
                            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create())
                            c = page.canvas
                            drawPaperBackground(c, paperBg, rulePaint, isPrintable)
                            cursorY = MARGIN_TOP.toFloat()
                        }
                        drawSketchOnPdfCanvas(c, strokes, MARGIN_X.toFloat(), cursorY, boxW, boxH)
                        cursorY += boxH + 14f
                    }
                }

                // Embedded bounded photos (decoded at 512px max and recycled immediately)
                if (includePhotos) {
                    val photos = attachmentsByEntryId[entry.id].orEmpty()
                    for (photo in photos) {
                        val bmp = DiaryMediaStorage.decodeBoundedBitmap(
                            context = context,
                            relativePath = photo.relativePath,
                            maxDimensionPx = 512,
                            isEncryptedFile = photo.isEncryptedFile
                        ) ?: continue
                        val targetW = 190f
                        val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat()
                        val targetH = (targetW * aspect).coerceIn(90f, 220f)
                        if (cursorY + targetH + 20f > maxBottomY) {
                            drawPageFooter(c, pageNumber - 1, metaPaint)
                            pdf.finishPage(page)
                            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create())
                            c = page.canvas
                            drawPaperBackground(c, paperBg, rulePaint, isPrintable)
                            cursorY = MARGIN_TOP.toFloat()
                        }
                        val dst = Rect(MARGIN_X, cursorY.toInt(), (MARGIN_X + targetW).toInt(), (cursorY + targetH).toInt())
                        c.drawBitmap(bmp, null, dst, null)
                        bmp.recycle()
                        cursorY += targetH + 14f
                    }
                }

                drawPageFooter(c, pageNumber - 1, metaPaint)
                pdf.finishPage(page)
            }

            val outDir = prepareExportDir(context)
            val safeName = notebook.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "diary" }
            val outFile = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            return DiaryExportResult(outFile, uri, "application/pdf", pageNumber - 1)
        } finally {
            pdf.close()
        }
    }

    private fun drawSketchOnPdfCanvas(
        c: Canvas,
        strokes: List<DiaryStroke>,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        c.drawRect(left, top, left + width, top + height, framePaint)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (st in strokes) {
            if (st.points.isEmpty() || st.tool == DiarySketchTool.ERASER) continue
            p.color = st.colorHex.toInt()
            p.alpha = (st.opacity.coerceIn(0.1f, 1f) * 255).toInt()
            p.strokeWidth = (st.strokeWidthFraction * width).coerceAtLeast(1.2f)
            val path = Path()
            st.points.forEachIndexed { idx, pt ->
                val px = left + pt.x.coerceIn(0f, 1f) * width
                val py = top + pt.y.coerceIn(0f, 1f) * height
                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            c.drawPath(path, p)
        }
    }

    fun exportEntryPlainText(
        context: Context,
        notebookTitle: String,
        entry: JournalEntryEntity,
        asMarkdown: Boolean = true
    ): DiaryExportResult {
        val outDir = prepareExportDir(context)
        val ext = if (asMarkdown) "md" else "txt"
        val outFile = File(outDir, "entry_${entry.dateIso}_${System.currentTimeMillis()}.$ext")
        val content = buildString {
            if (asMarkdown) {
                appendLine("# ${entry.title.ifBlank { entry.dateIso }}")
                appendLine("_Notebook: $notebookTitle • Date: ${entry.dateIso}_")
                if (entry.tagsCsv.isNotBlank()) appendLine("_Tags: ${entry.tagsCsv}_")
                appendLine()
                append(entry.content)
            } else {
                appendLine("${entry.title.ifBlank { entry.dateIso }} ($notebookTitle - ${entry.dateIso})")
                appendLine("=".repeat(40))
                append(entry.content.replace(Regex("[#*_`>]"), ""))
            }
        }
        outFile.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        return DiaryExportResult(outFile, uri, if (asMarkdown) "text/markdown" else "text/plain", 1)
    }

    fun exportEntryPngSnapshot(
        context: Context,
        notebook: DiaryNotebookEntity,
        entry: JournalEntryEntity
    ): DiaryExportResult {
        val appearance = parseAppearance(notebook.appearanceJson)
        val w = 1080
        val h = 1520
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(appearance.effectivePaperHex().toInt())

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = appearance.effectiveLineHex().toInt()
            alpha = 150
            strokeWidth = 1.5f
        }
        var y = 160f
        while (y < h - 80f) {
            c.drawLine(64f, y, w - 64f, y, rulePaint)
            y += 46f
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = appearance.inkColorHex.toInt()
            textSize = 42f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = appearance.inkColorHex.toInt()
            textSize = 30f
            typeface = Typeface.SERIF
        }
        c.drawText(entry.title.ifBlank { entry.dateIso }, 76f, 118f, titlePaint)
        val layout = StaticLayout.Builder
            .obtain(entry.content, 0, entry.content.length, bodyPaint, w - 152)
            .setLineSpacing(8f, 1.25f)
            .build()
        c.save()
        c.translate(76f, 185f)
        layout.draw(c)
        c.restore()

        val outDir = prepareExportDir(context)
        val outFile = File(outDir, "page_${entry.dateIso}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        return DiaryExportResult(outFile, uri, "image/png", 1)
    }

    fun launchShareSheet(context: Context, result: DiaryExportResult, chooserTitle: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, result.contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun drawPaperBackground(
        c: Canvas,
        paperBg: Int,
        rulePaint: Paint,
        isPrintable: Boolean
    ) {
        c.drawColor(paperBg)
        if (!isPrintable) {
            var y = MARGIN_TOP + 22f
            while (y < PAGE_H - MARGIN_BOTTOM) {
                c.drawLine(MARGIN_X.toFloat(), y, (PAGE_W - MARGIN_X).toFloat(), y, rulePaint)
                y += 22f
            }
        }
    }

    private fun drawPageFooter(c: Canvas, pageNum: Int, paint: TextPaint) {
        c.drawText("Page $pageNum", PAGE_W / 2f - 18f, (PAGE_H - 22).toFloat(), paint)
    }
}

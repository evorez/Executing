package `in`.evorez.executing.data.backup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class ExecutionReportData(
    val periodLabel: String,
    val habitCompletionPercent: Int,
    val completedHabits: Int,
    val scheduledHabits: Int,
    val focusMinutes: Int,
    val prioritiesCompleted: Int,
    val prioritiesTotal: Int,
    val strongestArea: String,
    val growthArea: String,
    val reflectionSummary: String?,
    val includeHabits: Boolean = true,
    val includeFocus: Boolean = true,
    val includePriorities: Boolean = true,
    val includeReflection: Boolean = false
)

object ReportExporter {

    fun generatePngReportUri(context: Context, data: ExecutionReportData): Uri {
        val file = generatePngReportFile(context, data)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    internal fun generatePngReportFile(context: Context, data: ExecutionReportData): File {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)

            // Pure Obsidian editorial report card
            canvas.drawColor(Color.parseColor("#0A0B0E"))

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#14171D")
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#282D37")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F34C55")
                style = Paint.Style.FILL
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5F6F8")
                textSize = 54f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#9BA2B0")
                textSize = 30f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val metricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5F6F8")
                textSize = 68f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B8BECB")
                textSize = 32f
            }

            // Top branding bar
            val brandRedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EF232C")
                textSize = 54f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawCircle(92f, 110f, 10f, accentPaint)
            var bx = 120f
            canvas.drawText("E", bx, 126f, titlePaint)
            bx += titlePaint.measureText("E")
            canvas.drawText("X", bx, 126f, brandRedPaint)
            bx += brandRedPaint.measureText("X")
            canvas.drawText("ECUTING", bx, 126f, titlePaint)
            canvas.drawText("EVOREZ LABS  ·  ${data.periodLabel}", 82f, 180f, subPaint)

            // Hero completion card
            val heroRect = RectF(72f, 230f, width - 72f, 520f)
            canvas.drawRoundRect(heroRect, 28f, 28f, cardPaint)
            canvas.drawRoundRect(heroRect, 28f, 28f, borderPaint)

            if (data.includeHabits) {
                canvas.drawText("${data.habitCompletionPercent}%", 116f, 365f, metricPaint)
                canvas.drawText("Habit Execution Rate (${data.completedHabits}/${data.scheduledHabits})", 116f, 430f, labelPaint)
            } else {
                canvas.drawText("Execution Summary", 116f, 365f, titlePaint)
            }

            // Secondary stats grid
            var y = 560f
            if (data.includeFocus || data.includePriorities) {
                val box = RectF(72f, y, width - 72f, y + 210f)
                canvas.drawRoundRect(box, 28f, 28f, cardPaint)
                canvas.drawRoundRect(box, 28f, 28f, borderPaint)
                if (data.includeFocus) {
                    canvas.drawText("${data.focusMinutes} min", 116f, y + 100f, metricPaint.apply { textSize = 52f })
                    canvas.drawText("Deep Focus Time", 116f, y + 152f, subPaint)
                }
                if (data.includePriorities) {
                    canvas.drawText("${data.prioritiesCompleted}/${data.prioritiesTotal}", 580f, y + 100f, metricPaint.apply { textSize = 52f })
                    canvas.drawText("Top Priorities Done", 580f, y + 152f, subPaint)
                }
                y += 245f
            }

            // Highlights card
            val hiBox = RectF(72f, y, width - 72f, y + 260f)
            canvas.drawRoundRect(hiBox, 28f, 28f, cardPaint)
            canvas.drawRoundRect(hiBox, 28f, 28f, borderPaint)
            canvas.drawText("Strongest Area", 116f, y + 68f, subPaint)
            canvas.drawText(data.strongestArea, 116f, y + 114f, labelPaint)
            canvas.drawText("Area to Refine", 116f, y + 178f, subPaint)
            canvas.drawText(data.growthArea, 116f, y + 224f, labelPaint)

            // Footer philosophy
            canvas.drawText("Less intention. More execution.", 82f, height - 86f, subPaint)

            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "executing_report_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                out.flush()
            }
            cleanupOldReports(dir = dir, keepFile = file)
            return file
        } finally {
            bitmap.recycle()
        }
    }

    fun generatePdfReportUri(context: Context, data: ExecutionReportData): Uri {
        val file = generatePdfReportFile(context, data)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    internal fun generatePdfReportFile(context: Context, data: ExecutionReportData): File {
        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val c = page.canvas

            val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 13f
            }
            val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GRAY
                textSize = 11f
            }

            var y = 60f
            val brandRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EF232C")
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            var px = 48f
            c.drawText("E", px, y, title); px += title.measureText("E")
            c.drawText("X", px, y, brandRed); px += brandRed.measureText("X")
            c.drawText("ECUTING — Execution Report", px, y, title)
            y += 22f
            c.drawText("EVOREZ LABS  ·  ${data.periodLabel}", 48f, y, muted)
            y += 34f

            if (data.includeHabits) {
                c.drawText("Habit Completion: ${data.habitCompletionPercent}% (${data.completedHabits}/${data.scheduledHabits} scheduled)", 48f, y, body)
                y += 24f
            }
            if (data.includeFocus) {
                c.drawText("Focus Sessions Logged: ${data.focusMinutes} minutes", 48f, y, body)
                y += 24f
            }
            if (data.includePriorities) {
                c.drawText("Top Priorities Completed: ${data.prioritiesCompleted} / ${data.prioritiesTotal}", 48f, y, body)
                y += 24f
            }
            y += 12f
            c.drawText("Strongest Area: ${data.strongestArea}", 48f, y, body)
            y += 22f
            c.drawText("Focus for Improvement: ${data.growthArea}", 48f, y, body)
            y += 28f

            if (data.includeReflection && !data.reflectionSummary.isNullOrBlank()) {
                c.drawText("Reflection Notes:", 48f, y, title.apply { textSize = 14f })
                y += 20f
                data.reflectionSummary.lines().take(12).forEach { line ->
                    c.drawText(line.take(80), 48f, y, body)
                    y += 18f
                }
            }

            c.drawText("Generated locally offline · Less intention. More execution.", 48f, 800f, muted)
            pdf.finishPage(page)

            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "executing_report_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
                out.flush()
            }
            cleanupOldReports(dir = dir, keepFile = file)
            return file
        } finally {
            pdf.close()
        }
    }

    private const val REPORT_FILE_PREFIX = "executing_report_"
    private const val MAX_REPORT_AGE_MS = 24L * 60L * 60L * 1000L
    private const val KEEP_NEWEST_REPORTS = 5

    private fun cleanupOldReports(
        dir: File,
        keepFile: File? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!dir.exists() || !dir.isDirectory) return
        val candidates = dir.listFiles { f ->
            f.isFile && f.name.startsWith(REPORT_FILE_PREFIX)
        }?.sortedByDescending { it.lastModified() }.orEmpty()

        candidates.forEachIndexed { index, candidate ->
            if (keepFile != null && candidate.absolutePath == keepFile.absolutePath) return@forEachIndexed
            val isStale = (nowMillis - candidate.lastModified()) > MAX_REPORT_AGE_MS
            if (isStale || index >= KEEP_NEWEST_REPORTS) {
                runCatching { candidate.delete() }
            }
        }
    }
}

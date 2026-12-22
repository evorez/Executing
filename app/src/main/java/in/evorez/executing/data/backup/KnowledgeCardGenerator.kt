package `in`.evorez.executing.data.backup

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import `in`.evorez.executing.domain.model.ReaderThemeId
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.Locale

enum class KnowledgeCardKind(val badge: String, val label: String) {
    TAKEAWAY("KEY TAKEAWAY", "Personal Takeaway"),
    ORIGINAL_LESSON("APPLIED LESSON", "Original Lesson"),
    READING_MILESTONE("READING MILESTONE", "Reading Milestone"),
    COMPLETED_SUMMARY("BOOK COMPLETED", "Completed Summary"),
    PERSONAL_REFLECTION("PERSONAL REFLECTION", "Personal Reflection")
}

/**
 * Privacy-first Knowledge Share Card payload.
 * Never includes private notes or personal reflections unless [includePersonalReflection] is
 * explicitly enabled by the user, and never uses copyrighted commercial cover artwork.
 */
data class KnowledgeCardData(
    val kind: KnowledgeCardKind = KnowledgeCardKind.TAKEAWAY,
    val bookTitle: String,
    val bookAuthor: String,
    val categoryLabel: String,
    val primaryText: String,
    val personalReflectionText: String = "",
    val includePersonalReflection: Boolean = false,
    val readerTheme: ReaderThemeId = ReaderThemeId.PAPER,
    val readingMinutes: Int = 0,
    val progressPercent: Int = 0,
    val showBranding: Boolean = true,
    val dateIso: String = LocalDate.now().toString()
) {
    fun resolvedBodyText(): String = when {
        kind == KnowledgeCardKind.PERSONAL_REFLECTION && includePersonalReflection && personalReflectionText.isNotBlank() ->
            personalReflectionText.trim()
        kind == KnowledgeCardKind.PERSONAL_REFLECTION && !includePersonalReflection ->
            primaryText.trim()
        else -> primaryText.trim()
    }
}

object KnowledgeCardGenerator {

    private const val FILE_PREFIX = "executing_knowledge_"
    private const val MAX_AGE_MS = 24L * 60L * 60L * 1000L
    private const val KEEP_NEWEST = 5

    fun renderBitmap(
        data: KnowledgeCardData,
        format: FlexCardFormat,
        scaleDivisor: Int = 1
    ): Bitmap {
        val safeDivisor = scaleDivisor.coerceIn(1, 4)
        val w = (format.widthPx / safeDivisor).coerceAtLeast(240)
        val h = (format.heightPx / safeDivisor).coerceAtLeast(240)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(w / format.widthPx.toFloat(), h / format.heightPx.toFloat())
        drawCard(canvas, data, format.widthPx.toFloat(), format.heightPx.toFloat(), format)
        return bitmap
    }

    fun generatePngShareUri(
        context: Context,
        data: KnowledgeCardData,
        format: FlexCardFormat
    ): Uri {
        val bitmap = renderBitmap(data, format, scaleDivisor = 1)
        return try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(
                dir,
                "${FILE_PREFIX}${data.kind.name.lowercase(Locale.US)}_${format.name.lowercase(Locale.US)}_${System.currentTimeMillis()}.png"
            )
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            cleanupOldFiles(dir, file)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            bitmap.recycle()
        }
    }

    fun writePngToOutputStream(
        data: KnowledgeCardData,
        format: FlexCardFormat,
        outputStream: OutputStream
    ) {
        val bitmap = renderBitmap(data, format, scaleDivisor = 1)
        try {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            outputStream.flush()
        } finally {
            bitmap.recycle()
        }
    }

    fun saveToPicturesMediaStore(
        context: Context,
        data: KnowledgeCardData,
        format: FlexCardFormat
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val fileName = "${FILE_PREFIX}${data.kind.name.lowercase(Locale.US)}_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Executing")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                writePngToOutputStream(data, format, out)
            } ?: error("Cannot open MediaStore output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        }.getOrElse {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    fun buildShareIntent(uri: Uri, data: KnowledgeCardData): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${data.bookTitle} — ${data.kind.label}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawCard(
        canvas: Canvas,
        data: KnowledgeCardData,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val theme = data.readerTheme
        val paperInt = theme.paperHex.toInt()
        val inkInt = theme.textHex.toInt()
        val headingInt = theme.headingHex.toInt()
        val mutedInt = theme.secondaryTextHex.toInt()
        val accentInt = theme.accentHex.toInt()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                paperInt,
                blendArgb(paperInt, accentInt, if (theme.isDark) 0.14f else 0.08f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle geometric editorial rule framing the page
        val pad = 76f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = withAlpha(accentInt, 0.25f)
        }
        canvas.drawRoundRect(RectF(pad - 24f, pad - 24f, w - pad + 24f, h - pad + 24f), 32f, 32f, framePaint)

        // Top badge pill
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText(data.kind.badge, pad + 18f, pad + 56f, badgePaint)

        // Decorative accent bar
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInt }
        canvas.drawRoundRect(RectF(pad + 18f, pad + 78f, pad + 114f, pad + 85f), 4f, 4f, barPaint)

        // Main quote / insight text
        val isStory = format == FlexCardFormat.STORY
        val quoteTop = if (isStory) h * 0.24f else pad + 160f
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headingInt
            textSize = when {
                data.resolvedBodyText().length > 220 -> 40f
                data.resolvedBodyText().length > 130 -> 46f
                else -> 54f
            }
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val textWidth = (w - (pad + 18f) * 2f).toInt().coerceAtLeast(200)
        val layout = StaticLayout.Builder
            .obtain(data.resolvedBodyText(), 0, data.resolvedBodyText().length, bodyPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(14f, 1.18f)
            .setMaxLines(if (isStory) 14 else 9)
            .build()
        canvas.save()
        canvas.translate(pad + 18f, quoteTop)
        layout.draw(canvas)
        canvas.restore()

        // Attribution block near bottom
        val footerTop = h - pad - 150f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(inkInt, 0.15f)
            strokeWidth = 2f
        }
        canvas.drawLine(pad + 18f, footerTop - 28f, w - pad - 18f, footerTop - 28f, dividerPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headingInt
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.bookTitle, pad + 18f, footerTop + 20f, titlePaint)

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInt
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val subLine = buildString {
            append(data.bookAuthor)
            if (data.readingMinutes > 0) append("  ·  ${data.readingMinutes}m read")
            if (data.progressPercent > 0) append("  ·  ${data.progressPercent}%")
        }
        canvas.drawText(subLine, pad + 18f, footerTop + 62f, authorPaint)

        if (data.showBranding) {
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(mutedInt, 0.78f)
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.12f
            }
            canvas.drawText("EXECUTING LIBRARY", pad + 18f, h - pad - 14f, brandPaint)
        }
    }

    private fun withAlpha(argb: Int, alpha: Float): Int {
        val a = ((alpha.coerceIn(0f, 1f)) * 255f).toInt()
        return (a shl 24) or (argb and 0x00FFFFFF)
    }

    private fun blendArgb(a: Int, b: Int, ratio: Float): Int {
        val r = ((1f - ratio) * ((a shr 16) and 0xFF) + ratio * ((b shr 16) and 0xFF)).toInt()
        val g = ((1f - ratio) * ((a shr 8) and 0xFF) + ratio * ((b shr 8) and 0xFF)).toInt()
        val bl = ((1f - ratio) * (a and 0xFF) + ratio * (b and 0xFF)).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }

    private fun cleanupOldFiles(dir: File, keepFile: File) {
        val now = System.currentTimeMillis()
        val files = dir.listFiles { f -> f.isFile && f.name.startsWith(FILE_PREFIX) }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.forEachIndexed { idx, file ->
            if (file.absolutePath != keepFile.absolutePath &&
                (idx >= KEEP_NEWEST || (now - file.lastModified()) > MAX_AGE_MS)
            ) {
                runCatching { file.delete() }
            }
        }
    }
}

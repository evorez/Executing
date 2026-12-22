package `in`.evorez.executing.data.backup

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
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
import android.text.TextUtils
import androidx.core.content.FileProvider
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.DisciplineEmblemCanvasRenderer
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class FlexCardFormat(
    val widthPx: Int,
    val heightPx: Int,
    val label: String,
    val dimensionsLabel: String
) {
    STORY(1080, 1920, "Story (9:16)", "1080 × 1920"),
    SQUARE(1080, 1080, "Square (1:1)", "1080 × 1080"),
    PORTRAIT(1080, 1350, "Portrait (4:5)", "1080 × 1350")
}

enum class FlexCardCategory(
    val label: String,
    val badge: String,
    val defaultHeadline: String
) {
    STREAK_MILESTONE("Streak Milestone", "STREAK MILESTONE", "Unbroken Momentum"),
    WEEKLY_RECAP("Weekly Recap", "WEEKLY EXECUTION", "7-Day Discipline Report"),
    MONTHLY_RECAP("Monthly Recap", "MONTHLY EXECUTION", "30-Day Consistency"),
    VS_PAST_YOU("Vs Past You", "PERSONAL BEST DELTA", "Outperforming Past Self"),
    FOCUS_MILESTONE("Focus Milestone", "DEEP FOCUS", "Locked-In Hours"),
    RANK_ACHIEVEMENT("Rank Milestone", "DISCIPLINE RANK", "Earned Progression"),
    PERFECT_DAY("Perfect Day", "100% EXECUTION", "Clean Sweep Today"),
    BOSS_VICTORY("Boss Victory", "WEEKLY BOSS DEFEATED", "Conquered the Week")
}

enum class FlexThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED")
}

/**
 * Privacy-first Execution Flex Card payload.
 * Intentionally excludes journal entries, notes, tracker private fields, and app-usage / distraction logs.
 * Habit names are hidden by default ([showHabitNames] = false).
 */
data class ExecutionFlexCardData(
    val category: FlexCardCategory = FlexCardCategory.WEEKLY_RECAP,
    val edition: AppEdition = AppEdition.CLASSIC,
    val themeMode: FlexThemeMode = FlexThemeMode.DARK,
    val customAccentArgb: Int? = null,
    val showHabitNames: Boolean = false,
    val showExactCounts: Boolean = true,
    val showRankAndXp: Boolean = true,
    val displayName: String = "",
    val showQuote: Boolean = false,
    val quoteText: String = "",
    val showBranding: Boolean = true,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val weeklyRatePercent: Int = 0,
    val monthlyRatePercent: Int = 0,
    val vsPastYouDeltaLabel: String = "+0%",
    val vsPastYouPeriodLabel: String = "This Week vs Last Week",
    val totalFocusMinutes: Int = 0,
    val todayCompletedCount: Int = 0,
    val todayScheduledCount: Int = 0,
    val rank: DisciplineRank = DisciplineRank.UNRANKED,
    val totalXp: Int = 0,
    val level: Int = 1,
    val optionalHabitLabels: List<String> = emptyList(),
    val dateIso: String = LocalDate.now().toString(),
    val bossName: String = "",
    val bossDifficultyLabel: String = "",
    val bossDamageDealt: Int = 0,
    val bossDaysTaken: Int = 0,
    val bossFocusAttacks: Int = 0,
    val bossCriticalHits: Int = 0,
    val bossDefeatedCount: Int = 0
)

private data class FlexVisualPalette(
    val bgTop: Int,
    val bgBottom: Int,
    val cardFill: Int,
    val cardStroke: Int,
    val chipFill: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val accentSoft: Int
)

object ExecutionFlexCardGenerator {

    private const val FILE_PREFIX = "executing_flex_"
    private const val MAX_AGE_MS = 24L * 60L * 60L * 1000L
    private const val KEEP_NEWEST = 5

    fun renderBitmap(
        data: ExecutionFlexCardData,
        format: FlexCardFormat,
        scaleDivisor: Int = 1
    ): Bitmap {
        val safeDivisor = scaleDivisor.coerceIn(1, 4)
        val w = (format.widthPx / safeDivisor).coerceAtLeast(240)
        val h = (format.heightPx / safeDivisor).coerceAtLeast(240)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(w / format.widthPx.toFloat(), h / format.heightPx.toFloat())
        drawFlexCard(canvas, data, format.widthPx.toFloat(), format.heightPx.toFloat(), format)
        return bitmap
    }

    fun generatePngShareUri(
        context: Context,
        data: ExecutionFlexCardData,
        format: FlexCardFormat
    ): Uri {
        val bitmap = renderBitmap(data = data, format = format, scaleDivisor = 1)
        return try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(
                dir,
                "${FILE_PREFIX}${data.category.name.lowercase(Locale.US)}_${format.name.lowercase(Locale.US)}_${System.currentTimeMillis()}.png"
            )
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            cleanupOldFlexCards(dir = dir, keepFile = file)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            bitmap.recycle()
        }
    }

    fun writePngToOutputStream(
        data: ExecutionFlexCardData,
        format: FlexCardFormat,
        outputStream: OutputStream
    ) {
        val bitmap = renderBitmap(data = data, format = format, scaleDivisor = 1)
        try {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            outputStream.flush()
        } finally {
            bitmap.recycle()
        }
    }

    fun saveToPicturesMediaStore(
        context: Context,
        data: ExecutionFlexCardData,
        format: FlexCardFormat
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val fileName = "${FILE_PREFIX}${data.category.name.lowercase(Locale.US)}_${System.currentTimeMillis()}.png"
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

    fun buildShareIntent(uri: Uri, data: ExecutionFlexCardData): Intent {
        val brandSuffix = if (data.showBranding) " in EXECUTING." else "."
        val text = when (data.category) {
            FlexCardCategory.STREAK_MILESTONE -> "${data.currentStreakDays}-day execution streak$brandSuffix"
            FlexCardCategory.WEEKLY_RECAP -> "${data.weeklyRatePercent}% weekly consistency$brandSuffix"
            FlexCardCategory.MONTHLY_RECAP -> "${data.monthlyRatePercent}% monthly execution rate$brandSuffix"
            FlexCardCategory.VS_PAST_YOU -> "${data.vsPastYouDeltaLabel} (${data.vsPastYouPeriodLabel})$brandSuffix"
            FlexCardCategory.FOCUS_MILESTONE -> "${data.totalFocusMinutes}m focused execution$brandSuffix"
            FlexCardCategory.RANK_ACHIEVEMENT -> "Rank ${data.rank.romanNumeral} · ${data.rank.title}$brandSuffix"
            FlexCardCategory.PERFECT_DAY -> "100% daily execution complete$brandSuffix"
            FlexCardCategory.BOSS_VICTORY -> "Defeated ${data.bossName.ifBlank { "Weekly Boss" }}$brandSuffix"
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newUri(null, "Executing Flex Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun cleanupOldFlexCards(
        dir: File,
        keepFile: File? = null,
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = MAX_AGE_MS,
        keepNewest: Int = KEEP_NEWEST
    ): Int {
        if (!dir.exists() || !dir.isDirectory) return 0
        val files = dir.listFiles { f ->
            f.isFile && f.name.startsWith(FILE_PREFIX) && f.name.endsWith(".png")
        }?.sortedByDescending { it.lastModified() }.orEmpty()
        var removed = 0
        files.forEachIndexed { idx, file ->
            if (keepFile != null && file.absolutePath == keepFile.absolutePath) return@forEachIndexed
            if ((nowMillis - file.lastModified()) > maxAgeMillis || idx >= keepNewest) {
                if (file.delete()) removed++
            }
        }
        return removed
    }

    private fun resolvePalette(data: ExecutionFlexCardData): FlexVisualPalette {
        val defaultAccent = when (data.edition) {
            AppEdition.CLASSIC -> Color.parseColor("#E85D3A")
            AppEdition.VERTEX -> Color.parseColor("#3B82F6")
            AppEdition.NEON -> Color.parseColor("#00E5FF")
            AppEdition.LUMINA -> Color.parseColor("#8B5CF6")
            AppEdition.MOCHI -> Color.parseColor("#F472B6")
            AppEdition.AURA -> Color.parseColor("#34D399")
        }
        val accent = data.customAccentArgb ?: defaultAccent
        val accentSoft = Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent))

        return when (data.themeMode) {
            FlexThemeMode.LIGHT -> when (data.edition) {
                AppEdition.MOCHI -> FlexVisualPalette(
                    bgTop = Color.parseColor("#FFF7FB"),
                    bgBottom = Color.parseColor("#F3ECFF"),
                    cardFill = Color.parseColor("#FFFFFF"),
                    cardStroke = Color.parseColor("#E9D5FF"),
                    chipFill = Color.parseColor("#FDF2F8"),
                    textPrimary = Color.parseColor("#1F1633"),
                    textSecondary = Color.parseColor("#5B4E75"),
                    textMuted = Color.parseColor("#8C7EA6"),
                    accent = accent,
                    accentSoft = accentSoft
                )
                AppEdition.AURA -> FlexVisualPalette(
                    bgTop = Color.parseColor("#F0FDF8"),
                    bgBottom = Color.parseColor("#E6F4F1"),
                    cardFill = Color.parseColor("#FFFFFF"),
                    cardStroke = Color.parseColor("#BCE3D4"),
                    chipFill = Color.parseColor("#ECFDF5"),
                    textPrimary = Color.parseColor("#0F2922"),
                    textSecondary = Color.parseColor("#3D6157"),
                    textMuted = Color.parseColor("#6E9187"),
                    accent = accent,
                    accentSoft = accentSoft
                )
                else -> FlexVisualPalette(
                    bgTop = Color.parseColor("#F8FAFC"),
                    bgBottom = Color.parseColor("#EEF2F7"),
                    cardFill = Color.parseColor("#FFFFFF"),
                    cardStroke = Color.parseColor("#DCE3EC"),
                    chipFill = Color.parseColor("#F1F5F9"),
                    textPrimary = Color.parseColor("#0F172A"),
                    textSecondary = Color.parseColor("#475569"),
                    textMuted = Color.parseColor("#64748B"),
                    accent = accent,
                    accentSoft = accentSoft
                )
            }
            FlexThemeMode.AMOLED -> FlexVisualPalette(
                bgTop = Color.BLACK,
                bgBottom = Color.BLACK,
                cardFill = Color.parseColor("#08090C"),
                cardStroke = Color.argb(90, Color.red(accent), Color.green(accent), Color.blue(accent)),
                chipFill = Color.parseColor("#111318"),
                textPrimary = Color.WHITE,
                textSecondary = Color.parseColor("#B8C0CC"),
                textMuted = Color.parseColor("#7D8796"),
                accent = accent,
                accentSoft = accentSoft
            )
            FlexThemeMode.DARK -> when (data.edition) {
                AppEdition.NEON -> FlexVisualPalette(
                    bgTop = Color.parseColor("#070A16"),
                    bgBottom = Color.parseColor("#100A24"),
                    cardFill = Color.parseColor("#0F152B"),
                    cardStroke = Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)),
                    chipFill = Color.parseColor("#171E3B"),
                    textPrimary = Color.parseColor("#F8FAFC"),
                    textSecondary = Color.parseColor("#B7C4E0"),
                    textMuted = Color.parseColor("#7E8FB5"),
                    accent = accent,
                    accentSoft = accentSoft
                )
                AppEdition.LUMINA -> FlexVisualPalette(
                    bgTop = Color.parseColor("#120E1D"),
                    bgBottom = Color.parseColor("#1F1733"),
                    cardFill = Color.parseColor("#1C162B"),
                    cardStroke = Color.parseColor("#3B2E58"),
                    chipFill = Color.parseColor("#271F3B"),
                    textPrimary = Color.parseColor("#F7F4FF"),
                    textSecondary = Color.parseColor("#C7BCDF"),
                    textMuted = Color.parseColor("#9285B2"),
                    accent = accent,
                    accentSoft = accentSoft
                )
                AppEdition.AURA -> FlexVisualPalette(
                    bgTop = Color.parseColor("#091614"),
                    bgBottom = Color.parseColor("#0F2420"),
                    cardFill = Color.parseColor("#112924"),
                    cardStroke = Color.parseColor("#254E45"),
                    chipFill = Color.parseColor("#173630"),
                    textPrimary = Color.parseColor("#ECFDF7"),
                    textSecondary = Color.parseColor("#A7D3C7"),
                    textMuted = Color.parseColor("#6EA194"),
                    accent = accent,
                    accentSoft = accentSoft
                )
                else -> FlexVisualPalette(
                    bgTop = Color.parseColor("#0B0D12"),
                    bgBottom = Color.parseColor("#151923"),
                    cardFill = Color.parseColor("#171B24"),
                    cardStroke = Color.parseColor("#2A3140"),
                    chipFill = Color.parseColor("#1F2533"),
                    textPrimary = Color.parseColor("#F8FAFC"),
                    textSecondary = Color.parseColor("#B4BECE"),
                    textMuted = Color.parseColor("#7D8798"),
                    accent = accent,
                    accentSoft = accentSoft
                )
            }
        }
    }

    private fun drawFlexCard(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val pal = resolvePalette(data)
        // Base background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w * 0.4f, h, pal.bgTop, pal.bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        when (data.edition) {
            AppEdition.CLASSIC -> drawClassicComposition(canvas, data, pal, w, h, format)
            AppEdition.VERTEX -> drawVertexComposition(canvas, data, pal, w, h, format)
            AppEdition.NEON -> drawNeonComposition(canvas, data, pal, w, h, format)
            AppEdition.LUMINA -> drawLuminaComposition(canvas, data, pal, w, h, format)
            AppEdition.MOCHI -> drawMochiComposition(canvas, data, pal, w, h, format)
            AppEdition.AURA -> drawAuraComposition(canvas, data, pal, w, h, format)
        }
    }

    // 1. CLASSIC — Editorial Monolith: strong left spine bar, masthead hairline rule, asymmetric ledger
    private fun drawClassicComposition(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val marginX = 68f
        val marginY = verticalMarginFor(format)
        val cardRect = RectF(marginX, marginY, w - marginX, h - marginY)
        drawCardShell(canvas, cardRect, 24f, pal, strokeW = 2.5f)

        // Left vertical spine accent bar inside frame
        val spinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accent }
        canvas.drawRoundRect(
            RectF(cardRect.left + 32f, cardRect.top + 48f, cardRect.left + 44f, cardRect.bottom - 48f),
            6f, 6f, spinePaint
        )

        val padX = cardRect.left + 76f
        val rightX = cardRect.right - 60f
        val cw = rightX - padX
        var y = cardRect.top + 78f

        y = drawHeaderRow(canvas, data, pal, padX, rightX, y)
        // Editorial full-width divider rule
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.cardStroke; strokeWidth = 2f }
        canvas.drawLine(padX, y + 18f, rightX, y + 18f, rulePaint)
        y += 56f

        val isCompact = format == FlexCardFormat.SQUARE
        val emblemReserve = if (data.showRankAndXp && data.rank != DisciplineRank.UNRANKED && !isCompact) 180f else 0f
        drawHeroBlock(canvas, data, pal, padX, rightX - emblemReserve, y, centered = false, isCompact = isCompact, serifHero = false)
        if (emblemReserve > 0f) {
            DisciplineEmblemCanvasRenderer.drawEmblem(canvas, data.rank, rightX - 88f, y + 120f, 76f, true)
        }
        y += if (isCompact) 215f else 285f

        // 2x2 Ledger Grid with thin hairline dividers
        y = drawStatBentoGrid(canvas, data, pal, padX, cw, y, cornerRadius = 14f, isCompact = isCompact)
        y = drawOptionalExtras(canvas, data, pal, padX, cw, y + 16f, cardRect.bottom - 90f, centered = false)
        drawFooterRow(canvas, data, pal, padX, rightX, cardRect.bottom - 48f)
    }

    // 2. VERTEX — Precision Blueprint: chamfered corner reticles, coordinate grid, horizontal progress bars
    private fun drawVertexComposition(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent
            strokeWidth = 5f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(46f, 46f, 128f, 46f, cornerPaint)
        canvas.drawLine(46f, 46f, 46f, 128f, cornerPaint)
        canvas.drawLine(w - 46f, h - 46f, w - 128f, h - 46f, cornerPaint)
        canvas.drawLine(w - 46f, h - 46f, w - 46f, h - 128f, cornerPaint)

        val marginX = 72f
        val marginY = verticalMarginFor(format)
        val cardRect = RectF(marginX, marginY, w - marginX, h - marginY)
        // Chamfered polygon path
        val cut = 34f
        val chamferPath = Path().apply {
            moveTo(cardRect.left + cut, cardRect.top)
            lineTo(cardRect.right - cut, cardRect.top)
            lineTo(cardRect.right, cardRect.top + cut)
            lineTo(cardRect.right, cardRect.bottom - cut)
            lineTo(cardRect.right - cut, cardRect.bottom)
            lineTo(cardRect.left + cut, cardRect.bottom)
            lineTo(cardRect.left, cardRect.bottom - cut)
            lineTo(cardRect.left, cardRect.top + cut)
            close()
        }
        canvas.drawPath(chamferPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.cardFill })
        canvas.drawPath(chamferPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.cardStroke; style = Paint.Style.STROKE; strokeWidth = 2.5f
        })

        val padX = cardRect.left + 58f
        val rightX = cardRect.right - 58f
        val cw = rightX - padX
        var y = cardRect.top + 74f

        y = drawHeaderRow(canvas, data, pal, padX, rightX, y, mono = true)
        y += 44f
        val isCompact = format == FlexCardFormat.SQUARE
        drawHeroBlock(canvas, data, pal, padX, rightX, y, centered = false, isCompact = isCompact, monoHero = true)
        y += if (isCompact) 210f else 270f

        // Stacked Telemetry Bars (distinct from 2x2 bento!)
        val barH = if (isCompact) 66f else 84f
        val barGap = 16f
        val telemetry = listOf(
            Triple("WEEKLY CONSISTENCY", if (data.showExactCounts) "${data.weeklyRatePercent}%" else "ON TRACK", data.weeklyRatePercent / 100f),
            Triple("30-DAY CONSISTENCY", if (data.showExactCounts) "${data.monthlyRatePercent}%" else "ACTIVE", data.monthlyRatePercent / 100f),
            Triple("CURRENT / BEST STREAK", if (data.showExactCounts) "${data.currentStreakDays}d / ${data.bestStreakDays}d" else "ACTIVE", (data.currentStreakDays / data.bestStreakDays.coerceAtLeast(7).toFloat()).coerceIn(0f, 1f))
        )
        telemetry.forEach { (label, value, frac) ->
            val r = RectF(padX, y, rightX, y + barH)
            canvas.drawRect(r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.chipFill })
            canvas.drawRect(RectF(r.left, r.bottom - 6f, r.left + r.width() * frac.coerceIn(0.05f, 1f), r.bottom), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accent })
            drawSingleLineEllipsized(canvas, label, padX + 20f, y + barH * 0.62f, cw * 0.58f, pal.textMuted, 21f, Typeface.MONOSPACE, bold = true)
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.textPrimary; textSize = if (isCompact) 28f else 32f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val vw = valPaint.measureText(value)
            canvas.drawText(value, rightX - 20f - vw, y + barH * 0.64f, valPaint)
            y += barH + barGap
        }
        if (data.showRankAndXp && data.rank != DisciplineRank.UNRANKED && !isCompact) {
            DisciplineEmblemCanvasRenderer.drawEmblem(canvas, data.rank, rightX - 78f, cardRect.top + 250f, 68f, true)
        }
        y = drawOptionalExtras(canvas, data, pal, padX, cw, y + 8f, cardRect.bottom - 90f, centered = false)
        drawFooterRow(canvas, data, pal, padX, rightX, cardRect.bottom - 48f, mono = true)
    }

    // 3. NEON — Cyber HUD: dark matrix grid, glowing halo ring around centered hero, terminal cells
    private fun drawNeonComposition(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
            strokeWidth = 2f
        }
        var gx = 0f
        while (gx <= w) { canvas.drawLine(gx, 0f, gx, h, gridPaint); gx += 84f }
        var gy = 0f
        while (gy <= h) { canvas.drawLine(0f, gy, w, gy, gridPaint); gy += 84f }

        val marginX = 68f
        val marginY = verticalMarginFor(format)
        val cardRect = RectF(marginX, marginY, w - marginX, h - marginY)
        drawCardShell(canvas, cardRect, 28f, pal, strokeW = 3.5f)

        val padX = cardRect.left + 58f
        val rightX = cardRect.right - 58f
        val cw = rightX - padX
        val cx = w / 2f
        var y = cardRect.top + 74f

        y = drawHeaderRow(canvas, data, pal, padX, rightX, y, mono = true)
        val isCompact = format == FlexCardFormat.SQUARE

        // Centered Glowing HUD Ring around hero metric
        val ringCenterY = y + if (isCompact) 145f else 210f
        val ringR = if (isCompact) 115f else 155f
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, ringCenterY, ringR * 1.45f,
                Color.argb(72, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, ringCenterY, ringR * 1.45f, haloPaint)
        canvas.drawCircle(cx, ringCenterY, ringR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.cardStroke; style = Paint.Style.STROKE; strokeWidth = 4f
        })
        canvas.drawArc(
            RectF(cx - ringR, ringCenterY - ringR, cx + ringR, ringCenterY + ringR),
            -90f,
            (data.weeklyRatePercent.coerceIn(12, 100) / 100f) * 360f,
            false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.accent; style = Paint.Style.STROKE; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND
            }
        )

        val heroVal = heroMetricValue(data)
        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.textPrimary; textSize = if (isCompact) 72f else 92f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(heroVal, cx, ringCenterY + 24f, hp)
        val heroSubLabel = heroMetricLabel(data)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent; textSize = if (isCompact) 18f else 22f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val maxRingTextW = ringR * 1.68f
        while (sp.measureText(heroSubLabel) > maxRingTextW && sp.textSize > 13f) {
            sp.textSize -= 1.5f
        }
        canvas.drawText(heroSubLabel, cx, ringCenterY + 62f, sp)

        y = ringCenterY + ringR + if (isCompact) 36f else 64f
        y = drawStatBentoGrid(canvas, data, pal, padX, cw, y, cornerRadius = 18f, isCompact = isCompact, mono = true)
        drawOptionalExtras(canvas, data, pal, padX, cw, y + 14f, cardRect.bottom - 90f, centered = true)
        drawFooterRow(canvas, data, pal, padX, rightX, cardRect.bottom - 48f, mono = true)
    }

    // 4. LUMINA — Warm Celestial Glass: dual radial blooms, floating pill cards, soft gradient arc
    private fun drawLuminaComposition(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val bloom1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.2f, h * 0.22f, w * 0.7f, Color.argb(80, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent)), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        val bloom2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.85f, h * 0.78f, w * 0.65f, Color.argb(60, 244, 114, 182), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bloom1)
        canvas.drawRect(0f, 0f, w, h, bloom2)

        val marginX = 74f
        val marginY = verticalMarginFor(format)
        val cardRect = RectF(marginX, marginY, w - marginX, h - marginY)
        drawCardShell(canvas, cardRect, 52f, pal, strokeW = 2f)

        val padX = cardRect.left + 64f
        val rightX = cardRect.right - 64f
        val cw = rightX - padX
        var y = cardRect.top + 80f

        y = drawHeaderRow(canvas, data, pal, padX, rightX, y)
        y += 56f
        val isCompact = format == FlexCardFormat.SQUARE
        drawHeroBlock(canvas, data, pal, padX, rightX, y, centered = true, isCompact = isCompact, serifHero = false)
        y += if (isCompact) 205f else 270f

        // Floating pill stack (3 full-width soft glass pills in Story/Portrait, 2 in Square)
        val stats = buildStatGrid(data)
        val pillH = if (isCompact) 66f else 82f
        val pillGap = 16f
        stats.take(if (isCompact) 3 else 4).forEach { (label, value) ->
            val pr = RectF(padX, y, rightX, y + pillH)
            canvas.drawRoundRect(pr, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.chipFill })
            canvas.drawRoundRect(pr, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.cardStroke; style = Paint.Style.STROKE; strokeWidth = 1.5f })
            drawSingleLineEllipsized(canvas, label, padX + 34f, y + pillH * 0.60f, cw * 0.55f, pal.textMuted, 22f, Typeface.DEFAULT, bold = true)
            val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.textPrimary; textSize = if (isCompact) 30f else 36f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(value, rightX - 34f - vp.measureText(value), y + pillH * 0.63f, vp)
            y += pillH + pillGap
        }
        drawOptionalExtras(canvas, data, pal, padX, cw, y + 8f, cardRect.bottom - 90f, centered = true)
        drawFooterRow(canvas, data, pal, padX, rightX, cardRect.bottom - 48f)
    }

    // 5. MOCHI — Soft Pastel Bento: staggered playful orbs, wide oversized hero sticker tile, pill bubbles
    private fun drawMochiComposition(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(36, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
        }
        canvas.drawCircle(w * 0.14f, h * 0.14f, 160f, orbPaint)
        canvas.drawCircle(w * 0.88f, h * 0.84f, 210f, orbPaint)

        val marginX = 70f
        val marginY = verticalMarginFor(format)
        val cardRect = RectF(marginX, marginY, w - marginX, h - marginY)
        drawCardShell(canvas, cardRect, 64f, pal, strokeW = 3f)

        val padX = cardRect.left + 58f
        val rightX = cardRect.right - 58f
        val cw = rightX - padX
        var y = cardRect.top + 78f

        y = drawHeaderRow(canvas, data, pal, padX, rightX, y)
        y += 38f
        val isCompact = format == FlexCardFormat.SQUARE

        // Oversized soft hero sticker tile
        val heroTileH = if (isCompact) 210f else 285f
        val heroTile = RectF(padX, y, rightX, y + heroTileH)
        canvas.drawRoundRect(heroTile, 44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accentSoft })
        val mochiEmblemReserve = if (data.showRankAndXp && data.rank != DisciplineRank.UNRANKED && !isCompact) 172f else 0f
        drawHeroBlock(canvas, data, pal, padX + 34f, rightX - 34f - mochiEmblemReserve, y + 60f, centered = false, isCompact = isCompact)
        if (mochiEmblemReserve > 0f) {
            DisciplineEmblemCanvasRenderer.drawEmblem(canvas, data.rank, rightX - 96f, y + heroTileH * 0.5f, 70f, true)
        }
        y += heroTileH + 26f

        y = drawStatBentoGrid(canvas, data, pal, padX, cw, y, cornerRadius = 38f, isCompact = isCompact)
        drawOptionalExtras(canvas, data, pal, padX, cw, y + 14f, cardRect.bottom - 90f, centered = false)
        drawFooterRow(canvas, data, pal, padX, rightX, cardRect.bottom - 48f)
    }

    // 6. AURA — Ethereal Zen Mist: concentric ripple rings behind centered hero, serene serif editorial spine
    private fun drawAuraComposition(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        w: Float,
        h: Float,
        format: FlexCardFormat
    ) {
        val marginX = 76f
        val marginY = verticalMarginFor(format)
        val cardRect = RectF(marginX, marginY, w - marginX, h - marginY)
        drawCardShell(canvas, cardRect, 36f, pal, strokeW = 2f)

        val padX = cardRect.left + 64f
        val rightX = cardRect.right - 64f
        val cw = rightX - padX
        val cx = w / 2f
        var y = cardRect.top + 82f

        y = drawHeaderRow(canvas, data, pal, padX, rightX, y)
        val isCompact = format == FlexCardFormat.SQUARE

        // Concentric botanical ripple rings centered in upper half
        val rippleY = y + if (isCompact) 140f else 200f
        val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        listOf(105f, 155f, 205f).forEach { r ->
            if (!isCompact || r <= 155f) canvas.drawCircle(cx, rippleY, r, ripplePaint)
        }

        drawHeroBlock(canvas, data, pal, padX, rightX, y + 52f, centered = true, isCompact = isCompact, serifHero = true)
        y += if (isCompact) 245f else 330f

        // Thin zen divider + vertical spine between 2 side-by-side summary columns
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.cardStroke; strokeWidth = 2f }
        canvas.drawLine(padX + 40f, y, rightX - 40f, y, divPaint)
        y += 28f
        y = drawStatBentoGrid(canvas, data, pal, padX, cw, y, cornerRadius = 22f, isCompact = isCompact)
        drawOptionalExtras(canvas, data, pal, padX, cw, y + 14f, cardRect.bottom - 90f, centered = true)
        drawFooterRow(canvas, data, pal, padX, rightX, cardRect.bottom - 48f)
    }

    private fun verticalMarginFor(format: FlexCardFormat): Float = when (format) {
        FlexCardFormat.STORY -> 132f
        FlexCardFormat.PORTRAIT -> 90f
        FlexCardFormat.SQUARE -> 70f
    }

    private fun drawCardShell(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        pal: FlexVisualPalette,
        strokeW: Float
    ) {
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.cardFill })
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.cardStroke; style = Paint.Style.STROKE; strokeWidth = strokeW
        })
    }

    private fun drawHeaderRow(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        padX: Float,
        rightX: Float,
        startY: Float,
        mono: Boolean = false
    ): Float {
        val fam = if (mono) Typeface.MONOSPACE else Typeface.DEFAULT
        val leftText = when {
            data.displayName.isNotBlank() && data.showBranding -> "${data.displayName.trim()} · EXECUTING"
            data.displayName.isNotBlank() -> data.displayName.trim()
            data.showBranding -> "EXECUTING"
            else -> data.category.badge
        }
        drawSingleLineEllipsized(
            canvas = canvas,
            text = leftText.uppercase(Locale.US),
            x = padX,
            y = startY,
            maxWidth = (rightX - padX) * 0.62f,
            color = pal.textMuted,
            textSize = 24f,
            family = fam,
            bold = true
        )

        val editionText = data.edition.label.uppercase(Locale.US)
        val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent
            textSize = 21f
            typeface = Typeface.create(fam, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        val chipW = chipTextPaint.measureText(editionText) + 42f
        val chipRect = RectF(rightX - chipW, startY - 32f, rightX, startY + 14f)
        canvas.drawRoundRect(chipRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accentSoft })
        canvas.drawText(editionText, chipRect.left + 21f, startY - 2f, chipTextPaint)

        val badgeY = startY + 58f
        drawSingleLineEllipsized(
            canvas = canvas,
            text = data.category.badge,
            x = padX,
            y = badgeY,
            maxWidth = rightX - padX,
            color = pal.accent,
            textSize = 24f,
            family = fam,
            bold = true
        )
        return badgeY
    }

    private fun drawHeroBlock(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        padX: Float,
        rightX: Float,
        startY: Float,
        centered: Boolean,
        isCompact: Boolean,
        serifHero: Boolean = false,
        monoHero: Boolean = false
    ) {
        val fam = when {
            serifHero -> Typeface.SERIF
            monoHero -> Typeface.MONOSPACE
            else -> Typeface.DEFAULT
        }
        val heroValue = heroMetricValue(data)
        val heroSub = heroMetricLabel(data)
        val maxW = rightX - padX
        val heroSize = if (isCompact) 104f else 132f
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.textPrimary
            textSize = heroSize
            typeface = Typeface.create(fam, Typeface.BOLD)
            textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        }
        while (heroPaint.measureText(heroValue) > maxW && heroPaint.textSize > 52f) {
            heroPaint.textSize -= 6f
        }
        val xPos = if (centered) (padX + rightX) / 2f else padX
        val heroBaseline = startY + if (isCompact) 86f else 108f
        canvas.drawText(heroValue, xPos, heroBaseline, heroPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.textSecondary
            textSize = if (isCompact) 28f else 34f
            typeface = Typeface.create(fam, Typeface.BOLD)
            textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        }
        canvas.drawText(heroSub, xPos, heroBaseline + if (isCompact) 44f else 54f, subPaint)

        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.textMuted
            textSize = 24f
            textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        }
        canvas.drawText(data.category.defaultHeadline, xPos, heroBaseline + if (isCompact) 80f else 94f, detailPaint)
    }

    private fun drawStatBentoGrid(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        padX: Float,
        contentWidth: Float,
        startY: Float,
        cornerRadius: Float,
        isCompact: Boolean,
        mono: Boolean = false
    ): Float {
        val gap = 20f
        val cellW = (contentWidth - gap) / 2f
        val cellH = if (isCompact) 128f else 156f
        val stats = buildStatGrid(data)
        val fam = if (mono) Typeface.MONOSPACE else Typeface.DEFAULT

        stats.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val left = padX + col * (cellW + gap)
            val top = startY + row * (cellH + gap)
            val cellRect = RectF(left, top, left + cellW, top + cellH)
            canvas.drawRoundRect(cellRect, cornerRadius, cornerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.chipFill })
            canvas.drawRoundRect(cellRect, cornerRadius, cornerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.cardStroke; style = Paint.Style.STROKE; strokeWidth = 1.5f
            })
            drawSingleLineEllipsized(
                canvas = canvas,
                text = value,
                x = left + 26f,
                y = top + if (isCompact) 62f else 74f,
                maxWidth = cellW - 52f,
                color = pal.textPrimary,
                textSize = if (isCompact) 38f else 44f,
                family = fam,
                bold = true
            )
            drawSingleLineEllipsized(
                canvas = canvas,
                text = label,
                x = left + 26f,
                y = top + if (isCompact) 102f else 122f,
                maxWidth = cellW - 52f,
                color = pal.textMuted,
                textSize = 21f,
                family = fam,
                bold = true
            )
        }
        return startY + 2f * (cellH + gap)
    }

    private fun drawOptionalExtras(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        padX: Float,
        contentWidth: Float,
        startY: Float,
        maxBottomY: Float,
        centered: Boolean
    ): Float {
        var y = startY
        if (data.showHabitNames && data.optionalHabitLabels.isNotEmpty() && y + 40f < maxBottomY) {
            val joined = data.optionalHabitLabels.take(3).joinToString("  ·  ")
            drawWrappedText(
                canvas = canvas,
                text = joined,
                x = padX,
                y = y,
                width = contentWidth.toInt(),
                color = pal.textSecondary,
                textSize = 23f,
                maxLines = 2,
                italic = false,
                centered = centered
            )
            y += 58f
        }
        if (data.showQuote && data.quoteText.isNotBlank() && y + 54f < maxBottomY) {
            drawWrappedText(
                canvas = canvas,
                text = "“${data.quoteText.trim()}”",
                x = padX,
                y = y,
                width = contentWidth.toInt(),
                color = pal.textMuted,
                textSize = 23f,
                maxLines = 3,
                italic = true,
                centered = centered
            )
            y += 72f
        }
        return y
    }

    private fun drawFooterRow(
        canvas: Canvas,
        data: ExecutionFlexCardData,
        pal: FlexVisualPalette,
        padX: Float,
        rightX: Float,
        footerY: Float,
        mono: Boolean = false
    ) {
        val fam = if (mono) Typeface.MONOSPACE else Typeface.DEFAULT
        val formattedDate = runCatching {
            LocalDate.parse(data.dateIso).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
        }.getOrDefault(data.dateIso)
        canvas.drawText(
            formattedDate,
            padX,
            footerY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.textMuted; textSize = 22f; typeface = Typeface.create(fam, Typeface.NORMAL) }
        )

        val footerRightText = if (data.showRankAndXp) {
            "LVL ${data.level} · ${data.totalXp} XP"
        } else if (data.showBranding) {
            "EXECUTING · OFFLINE"
        } else {
            "BUILT OFFLINE"
        }
        val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent
            textSize = 22f
            typeface = Typeface.create(fam, Typeface.BOLD)
        }
        canvas.drawText(footerRightText, rightX - footerRightPaint.measureText(footerRightText), footerY, footerRightPaint)
    }

    private fun drawSingleLineEllipsized(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        color: Int,
        textSize: Float,
        family: Typeface,
        bold: Boolean
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = Typeface.create(family, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val ellipsized = TextUtils.ellipsize(text, tp, maxWidth.coerceAtLeast(40f), TextUtils.TruncateAt.END)
        canvas.drawText(ellipsized, 0, ellipsized.length, x, y, tp)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        color: Int,
        textSize: Float,
        maxLines: Int,
        italic: Boolean,
        centered: Boolean
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = Typeface.create(Typeface.DEFAULT, if (italic) Typeface.ITALIC else Typeface.NORMAL)
        }
        val alignment = if (centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, width.coerceAtLeast(100))
            .setAlignment(alignment)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun heroMetricValue(data: ExecutionFlexCardData): String {
        if (!data.showExactCounts) {
            return when (data.category) {
                FlexCardCategory.PERFECT_DAY -> "100%"
                FlexCardCategory.RANK_ACHIEVEMENT -> data.rank.title
                FlexCardCategory.BOSS_VICTORY -> "VICTORY"
                else -> "ACTIVE"
            }
        }
        return when (data.category) {
            FlexCardCategory.STREAK_MILESTONE -> "${data.currentStreakDays}d"
            FlexCardCategory.WEEKLY_RECAP -> "${data.weeklyRatePercent}%"
            FlexCardCategory.MONTHLY_RECAP -> "${data.monthlyRatePercent}%"
            FlexCardCategory.VS_PAST_YOU -> data.vsPastYouDeltaLabel
            FlexCardCategory.FOCUS_MILESTONE -> if (data.totalFocusMinutes >= 60) "${data.totalFocusMinutes / 60}h ${data.totalFocusMinutes % 60}m" else "${data.totalFocusMinutes}m"
            FlexCardCategory.RANK_ACHIEVEMENT -> if (data.rank == DisciplineRank.UNRANKED) "LVL ${data.level}" else "RANK ${data.rank.romanNumeral}"
            FlexCardCategory.PERFECT_DAY -> "${data.todayCompletedCount}/${data.todayScheduledCount.coerceAtLeast(data.todayCompletedCount)}"
            FlexCardCategory.BOSS_VICTORY -> "${data.bossDamageDealt} DMG"
        }
    }

    private fun heroMetricLabel(data: ExecutionFlexCardData): String {
        return when (data.category) {
            FlexCardCategory.STREAK_MILESTONE -> "CURRENT STREAK"
            FlexCardCategory.WEEKLY_RECAP -> "7-DAY EXECUTION RATE"
            FlexCardCategory.MONTHLY_RECAP -> "30-DAY CONSISTENCY"
            FlexCardCategory.VS_PAST_YOU -> data.vsPastYouPeriodLabel.uppercase(Locale.US)
            FlexCardCategory.FOCUS_MILESTONE -> "DEEP FOCUS TIME"
            FlexCardCategory.RANK_ACHIEVEMENT -> data.rank.title.uppercase(Locale.US)
            FlexCardCategory.PERFECT_DAY -> "TODAY'S EXECUTION"
            FlexCardCategory.BOSS_VICTORY -> data.bossName.ifBlank { "WEEKLY BOSS DEFEATED" }.uppercase(Locale.US)
        }
    }

    private fun buildStatGrid(data: ExecutionFlexCardData): List<Pair<String, String>> {
        if (data.category == FlexCardCategory.BOSS_VICTORY) {
            val diff = data.bossDifficultyLabel.ifBlank { "Standard" }
            val days = if (data.showExactCounts && data.bossDaysTaken > 0) "${data.bossDaysTaken}d" else "Won"
            val focus = if (data.showExactCounts) "${data.bossFocusAttacks} hits" else "Active"
            val crits = if (data.showExactCounts) "${data.bossCriticalHits} crits" else "${data.bossDefeatedCount} total"
            return listOf(
                "DIFFICULTY" to diff,
                "DAYS TAKEN" to days,
                "FOCUS ATTACKS" to focus,
                "CRIT HITS" to crits
            )
        }
        val streakVal = if (data.showExactCounts) "${data.currentStreakDays}d" else "Active"
        val bestVal = if (data.showExactCounts) "${data.bestStreakDays}d" else "—"
        val weekVal = if (data.showExactCounts) "${data.weeklyRatePercent}%" else "On Track"
        val monthVal = if (data.showExactCounts) "${data.monthlyRatePercent}%" else "Active"
        val rankVal = if (data.showRankAndXp) {
            if (data.rank == DisciplineRank.UNRANKED) "Level ${data.level}" else "${data.rank.romanNumeral} · ${data.rank.title}"
        } else {
            monthVal
        }
        return listOf(
            "STREAK" to streakVal,
            "BEST STREAK" to bestVal,
            "WEEKLY RATE" to weekVal,
            (if (data.showRankAndXp) "RANK" else "30D RATE") to rankVal
        )
    }
}

package `in`.evorez.executing.ui.screens.rewards

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import `in`.evorez.executing.domain.engine.ProgramBadgeMotif
import `in`.evorez.executing.domain.engine.ProgramBadgeShape
import `in`.evorez.executing.domain.engine.ProgramCompletionBadgeSpec
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProgramCompletionBadgeCanvas(
    spec: ProgramCompletionBadgeSpec,
    unlocked: Boolean,
    modifier: Modifier = Modifier.size(64.dp)
) {
    val primary = if (unlocked) Color(spec.primaryHex) else Color(0xFF475569)
    val secondary = if (unlocked) Color(spec.secondaryHex) else Color(0xFF1E293B)
    val accent = if (unlocked) Color(spec.accentHex) else Color(0xFF94A3B8)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = size.minDimension * 0.44f

        if (unlocked) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.28f), primary.copy(alpha = 0f)),
                    center = Offset(cx, cy),
                    radius = radius * 1.25f
                ),
                radius = radius * 1.25f,
                center = Offset(cx, cy)
            )
        }

        val fillBrush = Brush.linearGradient(
            colors = listOf(primary, secondary),
            start = Offset(cx - radius, cy - radius),
            end = Offset(cx + radius, cy + radius)
        )
        val rimBrush = Brush.linearGradient(
            colors = listOf(accent.copy(alpha = if (unlocked) 0.92f else 0.35f), primary.copy(alpha = 0.5f)),
            start = Offset(cx, cy - radius),
            end = Offset(cx, cy + radius)
        )

        val outerPath = buildBadgeShapePath(spec.shape, cx, cy, radius)
        drawPath(path = outerPath, brush = fillBrush)
        drawPath(
            path = outerPath,
            brush = rimBrush,
            style = Stroke(width = size.minDimension * 0.045f, join = StrokeJoin.Round)
        )

        val innerPath = buildBadgeShapePath(spec.shape, cx, cy, radius * 0.78f)
        drawPath(
            path = innerPath,
            color = accent.copy(alpha = if (unlocked) 0.32f else 0.14f),
            style = Stroke(width = size.minDimension * 0.02f, join = StrokeJoin.Round)
        )

        drawMotifGlyph(
            motif = spec.motif,
            cx = cx,
            cy = cy,
            r = radius * 0.44f,
            tint = if (unlocked) Color.White else accent.copy(alpha = 0.55f),
            highlight = accent
        )
    }
}

private fun buildBadgeShapePath(shape: ProgramBadgeShape, cx: Float, cy: Float, r: Float): Path {
    return Path().apply {
        when (shape) {
            ProgramBadgeShape.SHIELD -> {
                moveTo(cx, cy - r * 0.96f)
                lineTo(cx + r * 0.84f, cy - r * 0.62f)
                quadraticTo(cx + r * 0.86f, cy + r * 0.22f, cx, cy + r * 1.02f)
                quadraticTo(cx - r * 0.86f, cy + r * 0.22f, cx - r * 0.84f, cy - r * 0.62f)
                close()
            }
            ProgramBadgeShape.HEXAGON -> {
                for (i in 0 until 6) {
                    val angle = (-90.0 + i * 60.0) * PI / 180.0
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            ProgramBadgeShape.OCTAGON -> {
                for (i in 0 until 8) {
                    val angle = (-67.5 + i * 45.0) * PI / 180.0
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            ProgramBadgeShape.LAUREL -> {
                addOval(androidx.compose.ui.geometry.Rect(cx - r * 0.92f, cy - r * 0.92f, cx + r * 0.92f, cy + r * 0.92f))
            }
            ProgramBadgeShape.STAR_COMPASS -> {
                for (i in 0 until 8) {
                    val angle = (-90.0 + i * 45.0) * PI / 180.0
                    val rad = if (i % 2 == 0) r else r * 0.72f
                    val x = cx + (rad * cos(angle)).toFloat()
                    val y = cy + (rad * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            ProgramBadgeShape.CREST -> {
                moveTo(cx - r * 0.75f, cy - r * 0.82f)
                lineTo(cx + r * 0.75f, cy - r * 0.82f)
                lineTo(cx + r * 0.86f, cy + r * 0.18f)
                lineTo(cx, cy + r * 0.98f)
                lineTo(cx - r * 0.86f, cy + r * 0.18f)
                close()
            }
        }
    }
}

private fun DrawScope.drawMotifGlyph(
    motif: ProgramBadgeMotif,
    cx: Float,
    cy: Float,
    r: Float,
    tint: Color,
    highlight: Color
) {
    val strokeW = (r * 0.18f).coerceAtLeast(2f)
    when (motif) {
        ProgramBadgeMotif.OPEN_BOOK -> {
            val left = Path().apply {
                moveTo(cx, cy + r * 0.6f)
                quadraticTo(cx - r * 0.55f, cy + r * 0.35f, cx - r * 0.95f, cy + r * 0.52f)
                lineTo(cx - r * 0.95f, cy - r * 0.45f)
                quadraticTo(cx - r * 0.52f, cy - r * 0.62f, cx, cy - r * 0.32f)
                close()
            }
            val right = Path().apply {
                moveTo(cx, cy + r * 0.6f)
                quadraticTo(cx + r * 0.55f, cy + r * 0.35f, cx + r * 0.95f, cy + r * 0.52f)
                lineTo(cx + r * 0.95f, cy - r * 0.45f)
                quadraticTo(cx + r * 0.52f, cy - r * 0.62f, cx, cy - r * 0.32f)
                close()
            }
            drawPath(left, color = tint.copy(alpha = 0.88f))
            drawPath(right, color = tint.copy(alpha = 0.72f))
        }
        ProgramBadgeMotif.BOLT -> {
            val bolt = Path().apply {
                moveTo(cx + r * 0.16f, cy - r * 0.98f)
                lineTo(cx - r * 0.58f, cy + r * 0.08f)
                lineTo(cx - r * 0.04f, cy + r * 0.08f)
                lineTo(cx - r * 0.22f, cy + r * 0.98f)
                lineTo(cx + r * 0.6f, cy - r * 0.14f)
                lineTo(cx + r * 0.06f, cy - r * 0.14f)
                close()
            }
            drawPath(bolt, color = tint)
        }
        ProgramBadgeMotif.FLAME -> {
            val flame = Path().apply {
                moveTo(cx, cy - r * 0.98f)
                cubicTo(cx + r * 0.78f, cy - r * 0.22f, cx + r * 0.84f, cy + r * 0.78f, cx, cy + r * 0.92f)
                cubicTo(cx - r * 0.84f, cy + r * 0.78f, cx - r * 0.78f, cy - r * 0.22f, cx, cy - r * 0.98f)
                close()
            }
            drawPath(flame, color = tint.copy(alpha = 0.92f))
            drawCircle(color = highlight, radius = r * 0.26f, center = Offset(cx, cy + r * 0.28f))
        }
        ProgramBadgeMotif.COMPASS -> {
            drawCircle(color = tint, radius = r * 0.78f, center = Offset(cx, cy), style = Stroke(strokeW))
            val needle = Path().apply {
                moveTo(cx, cy - r * 0.66f)
                lineTo(cx + r * 0.22f, cy)
                lineTo(cx, cy + r * 0.66f)
                lineTo(cx - r * 0.22f, cy)
                close()
            }
            drawPath(needle, color = tint)
        }
        ProgramBadgeMotif.CRYSTAL -> {
            val crystal = Path().apply {
                moveTo(cx, cy - r * 0.96f)
                lineTo(cx + r * 0.74f, cy)
                lineTo(cx, cy + r * 0.96f)
                lineTo(cx - r * 0.74f, cy)
                close()
            }
            drawPath(crystal, color = tint.copy(alpha = 0.88f))
            drawLine(highlight, Offset(cx, cy - r * 0.96f), Offset(cx, cy + r * 0.96f), strokeWidth = strokeW * 0.7f)
        }
        ProgramBadgeMotif.WAVES -> {
            for (k in -1..1) {
                val y = cy + k * r * 0.42f
                val wave = Path().apply {
                    moveTo(cx - r * 0.85f, y)
                    quadraticTo(cx - r * 0.35f, y - r * 0.28f, cx, y)
                    quadraticTo(cx + r * 0.35f, y + r * 0.28f, cx + r * 0.85f, y)
                }
                drawPath(wave, color = tint, style = Stroke(strokeW, cap = StrokeCap.Round))
            }
        }
        ProgramBadgeMotif.CROWN -> {
            val crown = Path().apply {
                moveTo(cx - r * 0.84f, cy + r * 0.56f)
                lineTo(cx - r * 0.9f, cy - r * 0.36f)
                lineTo(cx - r * 0.36f, cy + r * 0.08f)
                lineTo(cx, cy - r * 0.76f)
                lineTo(cx + r * 0.36f, cy + r * 0.08f)
                lineTo(cx + r * 0.9f, cy - r * 0.36f)
                lineTo(cx + r * 0.84f, cy + r * 0.56f)
                close()
            }
            drawPath(crown, color = tint)
            drawRoundRect(
                color = highlight,
                topLeft = Offset(cx - r * 0.84f, cy + r * 0.64f),
                size = Size(r * 1.68f, r * 0.2f),
                cornerRadius = CornerRadius(r * 0.1f, r * 0.1f)
            )
        }
        ProgramBadgeMotif.SUNRISE -> {
            drawCircle(color = tint, radius = r * 0.46f, center = Offset(cx, cy + r * 0.18f))
            for (i in 0..4) {
                val a = (-165.0 + i * 37.5) * PI / 180.0
                drawLine(
                    color = highlight,
                    start = Offset(cx + (r * 0.62f * cos(a)).toFloat(), cy + r * 0.18f + (r * 0.62f * sin(a)).toFloat()),
                    end = Offset(cx + (r * 0.92f * cos(a)).toFloat(), cy + r * 0.18f + (r * 0.92f * sin(a)).toFloat()),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

fun shareProgramBadgeCard(
    context: Context,
    spec: ProgramCompletionBadgeSpec,
    unlockedDateIso: String?
) {
    runCatching {
        val width = 1080
        val height = 1080
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0F172A.toInt(), spec.secondaryHex.toInt(), 0xFF090D16.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = spec.accentHex.toInt()
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 48f, 48f, borderPaint)

        val medallionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                340f, 220f, 740f, 620f,
                spec.primaryHex.toInt(),
                spec.secondaryHex.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width / 2f, 410f, 180f, medallionPaint)
        canvas.drawCircle(width / 2f, 410f, 180f, borderPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.accentHex.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText(spec.categoryLabel.uppercase(), width / 2f, 150f, tagPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(spec.title, width / 2f, 700f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 36f
        }
        canvas.drawText(spec.subtitle, width / 2f, 770f, subPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.accentHex.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 30f
        }
        val footer = buildString {
            if (!unlockedDateIso.isNullOrBlank()) {
                append("Earned ")
                append(unlockedDateIso)
                append("  ·  ")
            }
            append("Executing")
        }
        canvas.drawText(footer, width / 2f, 940f, datePaint)

        val dir = File(context.cacheDir, "shared_badges").apply { mkdirs() }
        val file = File(dir, "${spec.badgeId}.png")
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Unlocked ${spec.title} (${spec.subtitle}) on Executing")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Program Badge"))
    }
}

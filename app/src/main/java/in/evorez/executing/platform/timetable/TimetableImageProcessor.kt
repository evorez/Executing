package `in`.evorez.executing.platform.timetable

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class TimetableCropSpec(
    val leftFrac: Float = 0f,
    val topFrac: Float = 0f,
    val rightFrac: Float = 1f,
    val bottomFrac: Float = 1f,
    val rotationDegrees: Int = 0
) {
    fun normalized(): TimetableCropSpec {
        val l = leftFrac.coerceIn(0f, 0.85f)
        val t = topFrac.coerceIn(0f, 0.85f)
        val r = rightFrac.coerceIn(l + 0.1f, 1f)
        val b = bottomFrac.coerceIn(t + 0.1f, 1f)
        val rot = ((rotationDegrees % 360) + 360) % 360
        return copy(leftFrac = l, topFrac = t, rightFrac = r, bottomFrac = b, rotationDegrees = rot)
    }
}

sealed interface DecodedImageOutcome {
    data class Success(val bitmap: Bitmap) : DecodedImageOutcome
    data class Failure(val reason: String) : DecodedImageOutcome
}

object TimetableImageProcessor {
    private const val TMP_DIR = "timetable_tmp"
    const val MAX_EDGE_PX = 2048
    const val MAX_SOURCE_BYTES = 20L * 1024L * 1024L

    fun createCameraCaptureUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, TMP_DIR).apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    fun clearTempCache(context: Context) {
        val dir = File(context.cacheDir, TMP_DIR)
        if (dir.exists()) {
            runCatching { dir.deleteRecursively() }
        }
    }

    fun deleteTempFile(file: File?) {
        if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
    }

    fun decodeBoundedBitmap(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = MAX_EDGE_PX
    ): DecodedImageOutcome {
        return runCatching {
            val resolver = context.contentResolver
            val sizeBytes = runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            }.getOrDefault(-1L)
            if (sizeBytes > MAX_SOURCE_BYTES) {
                return DecodedImageOutcome.Failure("Image is larger than 20 MB. Please choose a smaller screenshot or crop it first.")
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return DecodedImageOutcome.Failure("Could not read image from selected source.")

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return DecodedImageOutcome.Failure("Selected file is not a valid image.")
            }

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = resolver.openInputStream(uri)?.use { stream: InputStream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return DecodedImageOutcome.Failure("Failed to decode image.")

            DecodedImageOutcome.Success(bitmap)
        }.getOrElse {
            DecodedImageOutcome.Failure("Unable to open selected image.")
        }
    }

    fun applyCropAndRotation(source: Bitmap, spec: TimetableCropSpec): Bitmap {
        val norm = spec.normalized()
        val rotated = if (norm.rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(norm.rotationDegrees.toFloat()) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        val x = (norm.leftFrac * rotated.width).roundToInt().coerceIn(0, (rotated.width - 1).coerceAtLeast(0))
        val y = (norm.topFrac * rotated.height).roundToInt().coerceIn(0, (rotated.height - 1).coerceAtLeast(0))
        val w = ((norm.rightFrac - norm.leftFrac) * rotated.width).roundToInt().coerceIn(1, rotated.width - x)
        val h = ((norm.bottomFrac - norm.topFrac) * rotated.height).roundToInt().coerceIn(1, rotated.height - y)

        if (x == 0 && y == 0 && w == rotated.width && h == rotated.height) {
            return rotated
        }
        return Bitmap.createBitmap(rotated, x, y, w, h)
    }

    internal fun computeInSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        var sample = 1
        val maxDim = max(width, height)
        while ((maxDim / sample) > maxEdgePx) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }
}

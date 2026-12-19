package `in`.evorez.executing.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min

sealed interface AvatarSaveResult {
    data class Success(val path: String) : AvatarSaveResult
    data class Failure(val reason: String) : AvatarSaveResult
}

/**
 * Crash-safe local avatar loader, EXIF-corrector & atomic persister.
 *
 * Root-cause protections:
 * - Single-pass copy from ContentResolver into app cache so single-use/transient URIs
 *   never fail on a second or third openInputStream() call.
 * - Hard MAX_SOURCE_BYTES (25 MiB) stream guard against oversized files.
 * - Bounded inSampleSize calculation + <= 384px output to avoid OutOfMemoryError.
 * - Full EXIF orientation support (90/180/270 + flips/transposes).
 * - Atomic commit: writes & verifies new JPEG before deleting any prior avatar file.
 */
object AvatarImageHelper {
    const val MAX_AVATAR_PX = 384
    const val MAX_SOURCE_BYTES = 25L * 1024L * 1024L

    fun computeInSampleSize(srcWidth: Int, srcHeight: Int, targetMaxPx: Int = MAX_AVATAR_PX): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || targetMaxPx <= 0) return 1
        var sampleSize = 1
        val maxSide = targetMaxPx * 2
        while ((srcWidth / sampleSize) > maxSide || (srcHeight / sampleSize) > maxSide) {
            sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }

    fun copyBoundedToOutput(
        input: InputStream,
        output: OutputStream,
        maxBytes: Long = MAX_SOURCE_BYTES
    ): Long {
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Selected image exceeds the 25 MB limit.")
            }
            output.write(buf, 0, read)
        }
        output.flush()
        return total
    }

    fun saveDownsampledAvatarDetailed(context: Context, sourceUri: Uri): AvatarSaveResult {
        val tempSource = File(context.filesDir, "profile_raw_${System.currentTimeMillis()}.jpg")
        return try {
            val copiedBytes = try {
                val rawStream = context.contentResolver.openInputStream(sourceUri)
                    ?: context.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.createInputStream()
                rawStream?.use { input ->
                    tempSource.outputStream().use { out ->
                        copyBoundedToOutput(input, out, MAX_SOURCE_BYTES)
                    }
                } ?: return AvatarSaveResult.Failure("Unable to read the selected photo.")
            } catch (oom: OutOfMemoryError) {
                return AvatarSaveResult.Failure("Not enough memory to process that image.")
            } catch (e: SecurityException) {
                return AvatarSaveResult.Failure("Permission to access that photo was denied.")
            } catch (e: IllegalArgumentException) {
                return AvatarSaveResult.Failure(e.message ?: "Selected image is too large.")
            } catch (t: Throwable) {
                return AvatarSaveResult.Failure("Could not access the selected image.")
            }

            if (copiedBytes <= 0L || !tempSource.exists()) {
                return AvatarSaveResult.Failure("Selected image file is empty.")
            }

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempSource.absolutePath, boundsOpts)
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight

            val oriented = if (srcW > 0 && srcH > 0) {
                val sampleSize = computeInSampleSize(srcW, srcH, MAX_AVATAR_PX)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = try {
                    BitmapFactory.decodeFile(tempSource.absolutePath, decodeOpts)
                } catch (oom: OutOfMemoryError) {
                    null
                }
                if (decoded != null) {
                    try {
                        applyExifOrientation(decoded, tempSource.absolutePath)
                    } catch (_: Throwable) {
                        decoded
                    }
                } else {
                    decodeWithImageDecoder(tempSource)
                }
            } else {
                decodeWithImageDecoder(tempSource)
            } ?: return AvatarSaveResult.Failure("Unsupported or corrupted image format.")

            val side = min(oriented.width, oriented.height).coerceAtLeast(1)
            val cropX = ((oriented.width - side) / 2).coerceAtLeast(0)
            val cropY = ((oriented.height - side) / 2).coerceAtLeast(0)
            val cropped = if (oriented.width != oriented.height) {
                Bitmap.createBitmap(oriented, cropX, cropY, side, side).also {
                    if (it !== oriented) oriented.recycle()
                }
            } else {
                oriented
            }

            val finalBitmap = if (cropped.width > MAX_AVATAR_PX) {
                Bitmap.createScaledBitmap(cropped, MAX_AVATAR_PX, MAX_AVATAR_PX, true).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            val destTemp = File(context.filesDir, "profile_tmp_${System.currentTimeMillis()}.jpg")
            val destFinal = File(context.filesDir, "profile_${System.currentTimeMillis()}.jpg")
            try {
                FileOutputStream(destTemp).use { out ->
                    val ok = finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    out.flush()
                    if (!ok) {
                        runCatching { destTemp.delete() }
                        return AvatarSaveResult.Failure("Could not save processed avatar.")
                    }
                }
            } finally {
                runCatching { finalBitmap.recycle() }
            }

            if (!destTemp.exists() || destTemp.length() <= 0L) {
                runCatching { destTemp.delete() }
                return AvatarSaveResult.Failure("Processed avatar file was empty.")
            }

            if (!destTemp.renameTo(destFinal)) {
                destTemp.copyTo(destFinal, overwrite = true)
                runCatching { destTemp.delete() }
            }

            // Delete older avatars ONLY after the new avatar has succeeded on disk
            context.filesDir.listFiles()?.filter {
                (it.name.startsWith("profile_") || it.name.startsWith("profile_avatar_")) &&
                    it.absolutePath != destFinal.absolutePath &&
                    it.absolutePath != tempSource.absolutePath
            }?.forEach { runCatching { it.delete() } }

            AvatarSaveResult.Success(destFinal.absolutePath)
        } catch (oom: OutOfMemoryError) {
            AvatarSaveResult.Failure("Image is too large for device memory.")
        } catch (t: Throwable) {
            AvatarSaveResult.Failure("Failed to process selected image.")
        } finally {
            runCatching { tempSource.delete() }
        }
    }

    fun saveDownsampledAvatar(context: Context, sourceUri: Uri): String? {
        return when (val res = saveDownsampledAvatarDetailed(context, sourceUri)) {
            is AvatarSaveResult.Success -> res.path
            is AvatarSaveResult.Failure -> null
        }
    }

    fun deleteStoredAvatars(context: Context, currentPath: String = "") {
        runCatching {
            if (currentPath.isNotBlank()) {
                val f = File(currentPath)
                if (f.exists() && f.parentFile?.absolutePath == context.filesDir.absolutePath) {
                    f.delete()
                }
            }
            context.filesDir.listFiles()?.filter {
                it.name.startsWith("profile_") || it.name.startsWith("profile_avatar_")
            }?.forEach { runCatching { it.delete() } }
        }
    }

    private fun decodeWithImageDecoder(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return runCatching {
            val source = ImageDecoder.createSource(file)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                if (w > 0 && h > 0) {
                    val sample = computeInSampleSize(w, h, MAX_AVATAR_PX)
                    if (sample > 1) {
                        decoder.setTargetSize(
                            (w / sample).coerceAtLeast(1),
                            (h / sample).coerceAtLeast(1)
                        )
                    }
                }
            }
            if (decoded.config == Bitmap.Config.HARDWARE) {
                decoded.copy(Bitmap.Config.ARGB_8888, false).also { decoded.recycle() }
            } else {
                decoded
            }
        }.getOrNull()
    }

    private fun applyExifOrientation(bitmap: Bitmap, path: String): Bitmap {
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        var transformed = true
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> transformed = false
        }
        if (!transformed) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    fun decodeSampledAvatarBitmap(path: String, maxPx: Int = MAX_AVATAR_PX): Bitmap? {
        if (path.isBlank()) return null
        return runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile || file.length() <= 0L) return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            if (w <= 0 || h <= 0) return@runCatching null

            val sample = computeInSampleSize(w, h, maxPx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }
}

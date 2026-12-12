package com.evorez.executing.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Crash-safe local avatar loader & persister.
 * Always downsamples with inSampleSize and scales to <= 384px so high-megapixel camera photos
 * never trigger OutOfMemoryError or "Canvas: trying to draw too large bitmap".
 */
object AvatarImageHelper {
    private const val MAX_AVATAR_PX = 384

    fun saveDownsampledAvatar(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            while ((srcW / sampleSize) > MAX_AVATAR_PX * 2 || (srcH / sampleSize) > MAX_AVATAR_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@runCatching null

            val exifRotation = runCatching {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    val exif = ExifInterface(input)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            val oriented = if (exifRotation != 0f) {
                val matrix = Matrix().apply { postRotate(exifRotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            // Center-crop square and scale cleanly to <= MAX_AVATAR_PX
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

            val dest = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
            context.filesDir.listFiles()?.filter {
                it.name.startsWith("profile_avatar_") && it.absolutePath != dest.absolutePath
            }?.forEach { runCatching { it.delete() } }

            FileOutputStream(dest).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            finalBitmap.recycle()
            dest.absolutePath
        }.getOrNull()
    }

    fun decodeSampledAvatarBitmap(path: String, maxPx: Int = MAX_AVATAR_PX): Bitmap? {
        if (path.isBlank()) return null
        return runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile) return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            if (w <= 0 || h <= 0) return@runCatching null

            var sample = 1
            while (max(w / sample, h / sample) > maxPx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }
}

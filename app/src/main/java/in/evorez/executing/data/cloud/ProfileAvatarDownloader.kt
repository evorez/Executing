package `in`.evorez.executing.data.cloud

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object ProfileAvatarDownloader {
    private const val AVATAR_DIR_NAME = "account_avatars"
    private const val MAX_DOWNLOAD_BYTES = 2 * 1024 * 1024
    private const val TARGET_MAX_PX = 384

    fun avatarDir(context: Context): File = File(context.noBackupFilesDir, AVATAR_DIR_NAME)

    fun isAllowedAvatarHost(rawUrl: String): Boolean {
        // swallow-ok: URL validation: an unparseable URL must return false (not allowed), which it does on the next line
        val host = runCatching { URL(rawUrl).host.lowercase() }.getOrNull() ?: return false
        // swallow-ok: same validation path; false is the correct answer for a malformed URL
        val protocol = runCatching { URL(rawUrl).protocol.lowercase() }.getOrNull() ?: return false
        if (protocol != "https") return false
        return host == "lh3.googleusercontent.com" ||
            host.endsWith(".googleusercontent.com") ||
            host.endsWith(".ggpht.com")
    }

    suspend fun downloadAndCache(
        context: Context,
        accountKey: String,
        photoUrl: String
    ): String? = withContext(Dispatchers.IO) {
        if (accountKey.isBlank() || !isAllowedAvatarHost(photoUrl)) return@withContext null
        val safeName = accountKey.take(32).filter { it.isLetterOrDigit() }
        if (safeName.isEmpty()) return@withContext null

        val dir = avatarDir(context).apply { mkdirs() }
        val target = File(dir, "avatar_$safeName.jpg")
        val tmp = File(dir, "avatar_$safeName.tmp")

        return@withContext runCatching {
            val conn = (URL(photoUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
            }
            val rawBytes = try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0
                conn.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_DOWNLOAD_BYTES) return@runCatching null
                        out.write(buf, 0, read)
                    }
                }
                out.toByteArray()
            } finally {
                conn.disconnect()
            }
            if (rawBytes.isEmpty()) return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            if (maxDim <= 0) return@runCatching null
            var sampleSize = 1
            while (maxDim / sampleSize > TARGET_MAX_PX * 2) {
                sampleSize *= 2
            }
            val decoded = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: return@runCatching null

            val scaled = if (decoded.width > TARGET_MAX_PX || decoded.height > TARGET_MAX_PX) {
                val ratio = minOf(
                    TARGET_MAX_PX.toFloat() / decoded.width,
                    TARGET_MAX_PX.toFloat() / decoded.height
                )
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }
            try {
                FileOutputStream(tmp).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                    fos.flush()
                }
            } finally {
                scaled.recycle()
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            target.absolutePath
        }.getOrNull().also {
            if (tmp.exists()) runCatching { tmp.delete() }
        }
    }

    fun deleteForAccount(context: Context, accountKey: String) {
        val safeName = accountKey.take(32).filter { it.isLetterOrDigit() }
        if (safeName.isEmpty()) return
        runCatching { File(avatarDir(context), "avatar_$safeName.jpg").delete() }
    }

    fun deleteAll(context: Context) {
        runCatching { avatarDir(context).deleteRecursively() }
    }
}

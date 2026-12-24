package `in`.evorez.executing.platform.journal

import android.content.Context
import `in`.evorez.executing.data.workspace.AccountWorkspace
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import `in`.evorez.executing.platform.security.AndroidKeyStoreMasterKeyProvider
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

data class DiaryMediaStorageSummary(
    val photoCount: Int,
    val coverCount: Int,
    val totalBytes: Long
)

object DiaryMediaStorage {
    const val ROOT_DIR_NAME = "diary_media"
    const val MAX_PHOTO_DIMENSION_PX = 1920
    const val MAX_COVER_DIMENSION_PX = 1280
    const val MAX_SINGLE_MEDIA_BYTES = 10L * 1024L * 1024L
    const val MAX_BACKUP_MEDIA_TOTAL_BYTES = 24L * 1024L * 1024L

    private val MAGIC_ENC_HEADER = byteArrayOf('E'.code.toByte(), 'V'.code.toByte(), 'M'.code.toByte(), 1)
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private val SAFE_REL_PATH_REGEX = Regex("^[A-Za-z0-9_.-]+$")
    private val secureRandom = SecureRandom()

    /** Shared parent of every account's attachment folder. */
    fun sharedRootDir(context: Context): File = File(context.filesDir, ROOT_DIR_NAME)

    /**
     * Sprint 1 (Option B): attachments live in a per-account sub-folder named with the same
     * SHA-256 token as that account's database file, so one account can never read another's
     * voice notes, diary photos, notebook covers or sketches. While signed out the folder is the
     * empty `locked` folder.
     */
    fun rootDir(context: Context): File =
        File(sharedRootDir(context), AccountWorkspace.attachmentFolderName(context))
            .apply { if (!exists()) mkdirs() }

    fun isSafeRelativePath(relativePath: String): Boolean {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty() || trimmed.length > 160) return false
        if (trimmed.contains("..") || trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains('\u0000')) {
            return false
        }
        return SAFE_REL_PATH_REGEX.matches(trimmed)
    }

    fun resolveMediaFile(context: Context, relativePath: String): File? {
        if (!isSafeRelativePath(relativePath)) return null
        val root = rootDir(context)
        val candidate = File(root, relativePath.trim())
        val rootCanon = runCatching { root.canonicalPath }.getOrNull() ?: return null
        val candCanon = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        if (!candCanon.startsWith(rootCanon + File.separator)) return null
        return candidate
    }

    fun createNewRelativePath(prefix: String, extension: String = "jpg"): String {
        val cleanPrefix = prefix.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.ifBlank { "img" }
        val cleanExt = extension.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.ifBlank { "jpg" }
        val suffix = secureRandom.nextInt(9000) + 1000
        return "${cleanPrefix}_${System.currentTimeMillis()}_$suffix.$cleanExt"
    }

    /**
     * Imports an image from a Photo Picker or SAF URI, strips ALL EXIF metadata (including GPS
     * location, camera model, timestamps) while honoring EXIF orientation, downsamples to
     * bounded resolution, and persists into app-controlled private storage.
     */
    fun importStrippedImageFromUri(
        context: Context,
        sourceUri: Uri,
        isCustomCover: Boolean = false,
        encryptAtRest: Boolean = false,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): Triple<String, Long, Boolean>? {
        val maxDim = if (isCustomCover) MAX_COVER_DIMENSION_PX else MAX_PHOTO_DIMENSION_PX
        val prefix = if (isCustomCover) "cov" else "img"

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        val orientation = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        var inSampleSize = 1
        while ((origW / inSampleSize) > maxDim * 2 || (origH / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull() ?: return null

        val upright = applyOrientationAndScale(decoded, orientation, maxDim)
        if (upright !== decoded) decoded.recycle()

        // Re-encoding fresh JPEG bytes guarantees complete EXIF / GPS removal
        val jpegBytes = ByteArrayOutputStream().use { baos ->
            upright.compress(Bitmap.CompressFormat.JPEG, 86, baos)
            upright.recycle()
            baos.toByteArray()
        }
        if (jpegBytes.isEmpty() || jpegBytes.size.toLong() > MAX_SINGLE_MEDIA_BYTES) return null

        val relPath = createNewRelativePath(prefix, "jpg")
        val dest = resolveMediaFile(context, relPath) ?: return null
        return runCatching {
            if (encryptAtRest) {
                val enc = runCatching { encryptBytes(jpegBytes, keyProvider) }.getOrNull()
                if (enc != null) {
                    FileOutputStream(dest).use { it.write(enc) }
                    return@runCatching Triple(relPath, enc.size.toLong(), true)
                }
            }
            FileOutputStream(dest).use { it.write(jpegBytes) }
            Triple(relPath, jpegBytes.size.toLong(), false)
        }.getOrNull()
    }

    private fun applyOrientationAndScale(
        bitmap: Bitmap,
        orientation: Int,
        maxDim: Int
    ): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        }
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide > maxDim) {
            val scale = maxDim.toFloat() / maxSide.toFloat()
            matrix.postScale(scale, scale)
        }
        return if (matrix.isIdentity) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
    }

    fun readImageBytes(
        context: Context,
        relativePath: String,
        isEncryptedFile: Boolean = false,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): ByteArray? {
        val file = resolveMediaFile(context, relativePath) ?: return null
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_SINGLE_MEDIA_BYTES) return null
        return runCatching {
            val raw = file.readBytes()
            if (hasEncryptedHeader(raw)) {
                decryptBytes(raw, keyProvider)
            } else if (isEncryptedFile) {
                runCatching { decryptBytes(raw, keyProvider) }.getOrElse { raw }
            } else {
                raw
            }
        }.getOrNull()
    }

    fun decodeBoundedBitmap(
        context: Context,
        relativePath: String,
        maxDimensionPx: Int = 1024,
        isEncryptedFile: Boolean = false,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): Bitmap? {
        val bytes = readImageBytes(context, relativePath, isEncryptedFile, keyProvider) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while ((bounds.outWidth / sample) > maxDimensionPx * 2 || (bounds.outHeight / sample) > maxDimensionPx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun exportMediaForBackupBase64(
        context: Context,
        relativePath: String,
        isEncryptedFile: Boolean = false,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): String? {
        val bytes = readImageBytes(context, relativePath, isEncryptedFile, keyProvider) ?: return null
        if (bytes.size.toLong() > MAX_SINGLE_MEDIA_BYTES) return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun restoreMediaFromBackupBase64(
        context: Context,
        relativePath: String,
        payloadBase64: String,
        encryptAtRest: Boolean,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider,
        /** When set, the bytes are written into this staging folder instead of the workspace. */
        stagingDir: File? = null
    ): Boolean {
        val dest = if (stagingDir != null) {
            if (!isSafeRelativePath(relativePath)) return false
            if (!stagingDir.exists()) stagingDir.mkdirs()
            File(stagingDir, relativePath.trim())
        } else {
            resolveMediaFile(context, relativePath) ?: return false
        }
        val plainBytes = runCatching { Base64.decode(payloadBase64, Base64.DEFAULT) }.getOrNull() ?: return false
        if (plainBytes.isEmpty() || plainBytes.size.toLong() > MAX_SINGLE_MEDIA_BYTES) return false
        return runCatching {
            val out = if (encryptAtRest) encryptBytes(plainBytes, keyProvider) else plainBytes
            FileOutputStream(dest).use { it.write(out) }
            true
        }.getOrDefault(false)
    }

    fun deleteRelativeFile(context: Context, relativePath: String): Boolean {
        val file = resolveMediaFile(context, relativePath) ?: return false
        return if (file.exists()) file.delete() else true
    }

    fun deleteAllDiaryMedia(context: Context) {
        val dir = rootDir(context)
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }

    fun cleanupOrphans(context: Context, referencedRelativePaths: Set<String>) {
        val safeRefs = referencedRelativePaths.filter { isSafeRelativePath(it) }.toSet()
        rootDir(context).listFiles()?.forEach { child ->
            if (child.isFile && child.name !in safeRefs) {
                runCatching { child.delete() }
            }
        }
    }

    fun summarizeStorage(context: Context): DiaryMediaStorageSummary {
        val files = rootDir(context).listFiles()?.filter { it.isFile } ?: emptyList()
        val photoCount = files.count { it.name.startsWith("img_") }
        val coverCount = files.count { it.name.startsWith("cov_") }
        val totalBytes = files.sumOf { it.length().coerceAtLeast(0L) }
        return DiaryMediaStorageSummary(photoCount, coverCount, totalBytes)
    }

    private fun hasEncryptedHeader(bytes: ByteArray): Boolean =
        bytes.size > MAGIC_ENC_HEADER.size + GCM_IV_LEN &&
            bytes.sliceArray(0 until MAGIC_ENC_HEADER.size).contentEquals(MAGIC_ENC_HEADER)

    private fun encryptBytes(
        plain: ByteArray,
        keyProvider: SelectiveMasterKeyProvider
    ): ByteArray {
        val key = keyProvider.getOrCreateKey(hasExistingEncryptedData = false)
        val iv = ByteArray(GCM_IV_LEN).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plain)
        return ByteArray(MAGIC_ENC_HEADER.size + iv.size + ciphertext.size).apply {
            System.arraycopy(MAGIC_ENC_HEADER, 0, this, 0, MAGIC_ENC_HEADER.size)
            System.arraycopy(iv, 0, this, MAGIC_ENC_HEADER.size, iv.size)
            System.arraycopy(ciphertext, 0, this, MAGIC_ENC_HEADER.size + iv.size, ciphertext.size)
        }
    }

    private fun decryptBytes(
        payload: ByteArray,
        keyProvider: SelectiveMasterKeyProvider
    ): ByteArray? {
        if (!hasEncryptedHeader(payload)) return null
        val key = keyProvider.getExistingKeyOrNull() ?: return null
        val ivStart = MAGIC_ENC_HEADER.size
        val ctStart = ivStart + GCM_IV_LEN
        val iv = payload.copyOfRange(ivStart, ctStart)
        val ciphertext = payload.copyOfRange(ctStart, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }
}

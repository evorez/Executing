package `in`.evorez.executing.platform.journal

import android.content.Context
import `in`.evorez.executing.data.workspace.AccountWorkspace
import android.net.Uri
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.platform.security.AndroidKeyStoreMasterKeyProvider
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

data class VoiceStorageSummary(
    val recordingCount: Int,
    val totalBytes: Long
) {
    val formattedSize: String
        get() = VoiceJournalStorage.formatBytesCompact(totalBytes)
}

object VoiceJournalStorage {
    const val ROOT_DIR_NAME = "voice_journal"
    const val TMP_DIR_NAME = "tmp"
    const val MAX_SINGLE_RECORDING_BYTES = 25L * 1024L * 1024L
    const val MAX_BACKUP_AUDIO_TOTAL_BYTES = 10L * 1024L * 1024L
    private val MAGIC_ENC_HEADER = byteArrayOf('E'.code.toByte(), 'V'.code.toByte(), 'A'.code.toByte(), 1)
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

    fun tempDir(context: Context): File =
        File(rootDir(context), TMP_DIR_NAME).apply { if (!exists()) mkdirs() }

    /**
     * Strictly rejects path traversal (`..`, `/`, `\`, NUL) and verifies canonical containment.
     */
    fun isSafeRelativePath(relativePath: String): Boolean {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty() || trimmed.length > 160) return false
        if (trimmed.contains("..") || trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains('\u0000')) {
            return false
        }
        return SAFE_REL_PATH_REGEX.matches(trimmed)
    }

    fun resolveAudioFile(context: Context, relativePath: String): File? {
        if (!isSafeRelativePath(relativePath)) return null
        val root = rootDir(context)
        val candidate = File(root, relativePath.trim())
        val rootCanon = runCatching { root.canonicalPath }.getOrNull() ?: return null
        val candCanon = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        if (!candCanon.startsWith(rootCanon + File.separator)) return null
        return candidate
    }

    fun createTempRecordingFile(context: Context): File {
        val dir = tempDir(context)
        return File(dir, "rec_${System.currentTimeMillis()}.m4a.tmp")
    }

    fun createNewSavedRelativePath(extension: String = "m4a"): String {
        val cleanExt = extension.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.ifBlank { "m4a" }
        val suffix = (secureRandom.nextInt(9000) + 1000)
        return "vn_${System.currentTimeMillis()}_$suffix.$cleanExt"
    }

    /**
     * Moves a finalized recording temp file into private app storage, optionally encrypting at rest
     * with AES-256-GCM via Android Keystore when encryption is active.
     */
    fun commitTempRecording(
        context: Context,
        tempFile: File,
        encryptAtRest: Boolean,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): Pair<String, Boolean>? {
        if (!tempFile.exists() || tempFile.length() <= 0L) return null
        val relPath = createNewSavedRelativePath("m4a")
        val dest = resolveAudioFile(context, relPath) ?: return null
        return try {
            if (encryptAtRest) {
                val rawBytes = tempFile.readBytes()
                val encryptedOrNull = runCatching { encryptBytes(rawBytes, keyProvider) }.getOrNull()
                if (encryptedOrNull != null) {
                    FileOutputStream(dest).use { it.write(encryptedOrNull) }
                    tempFile.delete()
                    return relPath to true
                }
            }
            if (!tempFile.renameTo(dest)) {
                tempFile.inputStream().use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                tempFile.delete()
            }
            relPath to false
        } catch (_: Throwable) {
            runCatching { dest.delete() }
            null
        }
    }

    fun readAudioBytes(
        context: Context,
        attachment: VoiceJournalAttachmentEntity,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): ByteArray? {
        val file = resolveAudioFile(context, attachment.relativePath) ?: return null
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_SINGLE_RECORDING_BYTES) return null
        return runCatching {
            val bytes = file.readBytes()
            if (attachment.isEncryptedFile || hasEncryptedHeader(bytes)) {
                decryptBytes(bytes, keyProvider)
            } else {
                bytes
            }
        }.getOrNull()
    }

    fun writeImportedAudioBytes(
        context: Context,
        relativePath: String,
        plaintextAudioBytes: ByteArray,
        encryptAtRest: Boolean,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider,
        /** When set, the bytes are written into this staging folder instead of the workspace. */
        stagingDir: File? = null
    ): Pair<String, Boolean>? {
        if (plaintextAudioBytes.isEmpty() || plaintextAudioBytes.size > MAX_SINGLE_RECORDING_BYTES) return null
        val targetPath = if (isSafeRelativePath(relativePath)) relativePath.trim() else createNewSavedRelativePath("m4a")
        val dest = if (stagingDir != null) {
            if (!stagingDir.exists()) stagingDir.mkdirs()
            File(stagingDir, targetPath)
        } else {
            resolveAudioFile(context, targetPath) ?: return null
        }
        return runCatching {
            val encrypted = if (encryptAtRest) {
                runCatching { encryptBytes(plaintextAudioBytes, keyProvider) }.getOrNull()
            } else {
                null
            }
            val outBytes = encrypted ?: plaintextAudioBytes
            FileOutputStream(dest).use { it.write(outBytes) }
            targetPath to (encrypted != null)
        }.getOrNull()
    }

    /**
     * Produces a playable file for MediaPlayer. Encrypted attachments are decrypted to a temporary
     * private file which MUST be deleted by [releasePlaybackFile] when playback finishes.
     */
    fun preparePlaybackFile(context: Context, attachment: VoiceJournalAttachmentEntity): Pair<File, Boolean>? {
        val source = resolveAudioFile(context, attachment.relativePath) ?: return null
        if (!source.exists() || source.length() <= 0L) return null
        if (!attachment.isEncryptedFile) {
            return source to false
        }
        val plainBytes = readAudioBytes(context, attachment) ?: return null
        val tmp = File(tempDir(context), "play_${System.currentTimeMillis()}.m4a.tmp")
        return runCatching {
            FileOutputStream(tmp).use { it.write(plainBytes) }
            tmp to true
        }.getOrNull()
    }

    fun releasePlaybackFile(file: File?, isTemporary: Boolean) {
        if (isTemporary && file != null) {
            runCatching { file.delete() }
        }
    }

    fun deleteAttachmentFile(context: Context, relativePath: String) {
        val file = resolveAudioFile(context, relativePath) ?: return
        runCatching { if (file.exists()) file.delete() }
    }

    fun exportAttachmentToUri(
        context: Context,
        attachment: VoiceJournalAttachmentEntity,
        destUri: Uri
    ): Result<Long> = runCatching {
        val bytes = readAudioBytes(context, attachment)
            ?: error("Recording file is unavailable.")
        context.contentResolver.openOutputStream(destUri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("Unable to open export destination.")
        bytes.size.toLong()
    }

    fun calculateStorageUsage(
        context: Context,
        attachments: List<VoiceJournalAttachmentEntity>
    ): VoiceStorageSummary {
        var total = 0L
        var count = 0
        attachments.forEach { att ->
            val file = resolveAudioFile(context, att.relativePath)
            val len = if (file != null && file.exists()) file.length() else att.sizeBytes.coerceAtLeast(0L)
            if (len > 0L) {
                total += len
                count++
            }
        }
        return VoiceStorageSummary(recordingCount = count, totalBytes = total)
    }

    fun cleanupTempAndOrphans(
        context: Context,
        referencedRelativePaths: Set<String>,
        maxTempAgeMillis: Long = 10L * 60L * 1000L
    ) {
        val now = System.currentTimeMillis()
        val tmp = tempDir(context)
        runCatching {
            tmp.listFiles()?.forEach { f ->
                if (f.isFile && (now - f.lastModified() >= maxTempAgeMillis || f.name.startsWith("play_"))) {
                    f.delete()
                }
            }
        }
        val root = rootDir(context)
        runCatching {
            root.listFiles()?.forEach { f ->
                if (f.isFile && f.name !in referencedRelativePaths && (now - f.lastModified() >= 60_000L)) {
                    f.delete()
                }
            }
        }
    }

    fun deleteAllAudioFiles(context: Context) {
        runCatching { rootDir(context).deleteRecursively() }
    }

    private fun hasEncryptedHeader(bytes: ByteArray): Boolean =
        bytes.size > MAGIC_ENC_HEADER.size + GCM_IV_LEN &&
            bytes[0] == MAGIC_ENC_HEADER[0] &&
            bytes[1] == MAGIC_ENC_HEADER[1] &&
            bytes[2] == MAGIC_ENC_HEADER[2] &&
            bytes[3] == MAGIC_ENC_HEADER[3]

    internal fun encryptBytes(
        plain: ByteArray,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): ByteArray {
        val key = keyProvider.getOrCreateKey(hasExistingEncryptedData = false)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv: ByteArray
        if (keyProvider.usesPlatformGeneratedIv) {
            cipher.init(Cipher.ENCRYPT_MODE, key)
            iv = cipher.iv ?: error("Platform Keystore cipher did not provide IV.")
        } else {
            iv = ByteArray(GCM_IV_LEN).also { secureRandom.nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        val encrypted = cipher.doFinal(plain)
        return ByteArrayOutputStream(MAGIC_ENC_HEADER.size + iv.size + encrypted.size).apply {
            write(MAGIC_ENC_HEADER)
            write(iv)
            write(encrypted)
        }.toByteArray()
    }

    internal fun decryptBytes(
        envelope: ByteArray,
        keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider
    ): ByteArray {
        if (!hasEncryptedHeader(envelope)) return envelope
        val key = keyProvider.getExistingKeyOrNull()
            ?: error("Encryption key unavailable for voice note.")
        val ivStart = MAGIC_ENC_HEADER.size
        val cipherStart = ivStart + GCM_IV_LEN
        val iv = envelope.copyOfRange(ivStart, cipherStart)
        val ciphertext = envelope.copyOfRange(cipherStart, envelope.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun formatBytesCompact(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "${(safe / 1024.0).let { "%.1f".format(java.util.Locale.US, it) }} KB"
            else -> "${(safe / (1024.0 * 1024.0)).let { "%.1f".format(java.util.Locale.US, it) }} MB"
        }
    }

    fun formatDurationMs(durationMs: Long): String {
        val totalSec = (durationMs.coerceAtLeast(0L) / 1000L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return "%02d:%02d".format(java.util.Locale.US, min, sec)
    }
}

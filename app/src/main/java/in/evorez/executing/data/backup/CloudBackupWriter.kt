package `in`.evorez.executing.data.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class LinkedBackupDocument(
    val uri: Uri,
    val displayName: String,
    val lastModifiedMillis: Long
)

sealed interface CloudWriteOutcome {
    data class Success(
        val targetUri: Uri,
        val displayName: String?,
        val versioned: Boolean
    ) : CloudWriteOutcome

    data class Failure(
        val cause: Throwable,
        val previousBackupPreserved: Boolean
    ) : CloudWriteOutcome
}

interface BackupDocumentStorage {
    fun isTreeUri(uri: Uri): Boolean
    fun verifyAccess(uri: Uri): Boolean
    fun listChildDocuments(treeUri: Uri): List<LinkedBackupDocument>
    fun createChildDocument(treeUri: Uri, mimeType: String, displayName: String): Uri?
    fun deleteDocument(docUri: Uri): Boolean
    fun readBoundedBytes(docUri: Uri, maxBytes: Long): ByteArray?
    fun openWriteStream(docUri: Uri, mode: String = "wt"): OutputStream?
}

class AndroidBackupDocumentStorage(
    private val context: Context
) : BackupDocumentStorage {

    private val resolver: ContentResolver = context.contentResolver

    override fun isTreeUri(uri: Uri): Boolean = DocumentsContract.isTreeUri(uri)

    override fun verifyAccess(uri: Uri): Boolean {
        val hasPersistedWrite = resolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        if (!hasPersistedWrite) return false
        return if (isTreeUri(uri)) {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(uri, docId)
            runCatching {
                resolver.query(
                    docUri,
                    arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                    null,
                    null,
                    null
                )?.use { it.moveToFirst() } ?: false
            }.getOrDefault(false)
        } else {
            runCatching {
                resolver.openFileDescriptor(uri, "r")?.use { true } ?: false
            }.getOrDefault(false)
        }
    }

    override fun listChildDocuments(treeUri: Uri): List<LinkedBackupDocument> {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val out = ArrayList<LinkedBackupDocument>()
        runCatching {
            resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    val mod = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                    if (!docId.isNullOrBlank() && !name.isNullOrBlank()) {
                        out += LinkedBackupDocument(
                            uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId),
                            displayName = name,
                            lastModifiedMillis = mod
                        )
                    }
                }
            }
        }
        return out
    }

    override fun createChildDocument(treeUri: Uri, mimeType: String, displayName: String): Uri? {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        return DocumentsContract.createDocument(resolver, parentDocUri, mimeType, displayName)
    }

    override fun deleteDocument(docUri: Uri): Boolean {
        return runCatching { DocumentsContract.deleteDocument(resolver, docUri) }.getOrDefault(false)
    }

    override fun readBoundedBytes(docUri: Uri, maxBytes: Long): ByteArray? {
        return runCatching {
            resolver.openInputStream(docUri)?.use { input ->
                readStreamBounded(input, maxBytes)
            }
        }.getOrNull()
    }

    override fun openWriteStream(docUri: Uri, mode: String): OutputStream? {
        val primary = try {
            resolver.openOutputStream(docUri, mode)
        } catch (err: Exception) {
            BackupDiagnostics.record(
                BackupDiagnostics.CODE_STREAM_OPEN_FALLBACK,
                "openOutputStream($mode) failed for $docUri (${err.message ?: err::class.java.simpleName}); retrying in default mode"
            )
            null
        }
        // The fallback is allowed to throw: the caller must see a real failure rather than a null.
        return primary ?: resolver.openOutputStream(docUri)
    }

    private fun readStreamBounded(input: InputStream, maxBytes: Long): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }
}

/**
 * Writes linked cloud/SAF backups without destroying the last valid backup:
 * - For tree/folder URIs (where supported by the document provider), writes a new
 *   timestamped versioned document, deletes only the incomplete new file on failure,
 *   and prunes older auto-versioned backups only after the new write succeeds.
 * - For single-document URIs, snapshots the prior valid backup before truncating (`"wt"`)
 *   and automatically restores the previous bytes if the new write fails.
 */
object CloudBackupWriter {

    const val VERSIONED_PREFIX = "executing_backup_"
    const val ENCRYPTED_EXTENSION = ".execbak"
    const val JSON_EXTENSION = ".json"
    /**
     * Owner spec (roadmap, 1.2 "Latest three snapshots"): three app-managed versioned backups, plus
     * whatever the user made by hand (not app-managed, never pruned). The code used to keep five
     * while the roadmap promised three — the rows were verified in 2026-12-24's pass and the smaller
     * number won, because a promise is the smaller number when the code and the document disagree.
     */
    const val MAX_VERSIONED_BACKUPS = 3
    private val VERSION_TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
        .withZone(ZoneOffset.UTC)

    fun isAppManagedVersionedBackupName(displayName: String): Boolean {
        return displayName.startsWith(VERSIONED_PREFIX) &&
            (displayName.endsWith(ENCRYPTED_EXTENSION) || displayName.endsWith(JSON_EXTENSION))
    }

    fun writeBackupSafely(
        storage: BackupDocumentStorage,
        targetUri: Uri,
        payloadBytes: ByteArray,
        nowMillis: Long = System.currentTimeMillis()
    ): CloudWriteOutcome {
        return if (storage.isTreeUri(targetUri)) {
            writeVersionedToFolder(storage, targetUri, payloadBytes, nowMillis)
        } else {
            writeSingleDocumentWithRollback(storage, targetUri, payloadBytes)
        }
    }

    private fun isEncryptedPayloadBytes(payloadBytes: ByteArray): Boolean {
        val sampleLen = minOf(payloadBytes.size, 256)
        val prefix = String(payloadBytes, 0, sampleLen, Charsets.UTF_8)
        return PortableEncryptedBackupEngine.isPortableEncryptedBackup(prefix)
    }

    private fun verifyWrittenBackup(
        storage: BackupDocumentStorage,
        docUri: Uri,
        expectedBytes: ByteArray
    ): Boolean {
        val readBack = storage.readBoundedBytes(docUri, BackupManager.MAX_ENCRYPTED_BACKUP_BYTES)
            ?: return false
        if (readBack.isEmpty() || !readBack.contentEquals(expectedBytes)) {
            return false
        }
        val text = String(readBack, Charsets.UTF_8)
        return BackupManager.inspectBackupFormat(text) != BackupInputFormat.UNKNOWN
    }

    private fun writeVersionedToFolder(
        storage: BackupDocumentStorage,
        treeUri: Uri,
        payloadBytes: ByteArray,
        nowMillis: Long
    ): CloudWriteOutcome {
        val encrypted = isEncryptedPayloadBytes(payloadBytes)
        val ext = if (encrypted) ENCRYPTED_EXTENSION else JSON_EXTENSION
        val mime = if (encrypted) "application/octet-stream" else "application/json"
        val baseName = "${VERSIONED_PREFIX}${VERSION_TIMESTAMP_FMT.format(Instant.ofEpochMilli(nowMillis))}"
        val existingNames = storage.listChildDocuments(treeUri).map { it.displayName }.toSet()
        var candidateName = "$baseName$ext"
        var suffix = 1
        while (candidateName in existingNames) {
            candidateName = "${baseName}_$suffix$ext"
            suffix++
        }

        val createdUri = storage.createChildDocument(treeUri, mime, candidateName)
            ?: return CloudWriteOutcome.Failure(
                cause = IOException("Unable to create versioned backup file in linked folder."),
                previousBackupPreserved = true
            )

        return try {
            val out = storage.openWriteStream(createdUri, "wt")
                ?: throw IOException("Unable to open output stream for versioned backup file.")
            out.use { stream ->
                stream.write(payloadBytes)
                stream.flush()
            }
            if (!verifyWrittenBackup(storage, createdUri, payloadBytes)) {
                throw IOException("Backup write verification failed after writing to destination.")
            }
            pruneOldVersionedBackups(storage, treeUri, keepUri = createdUri)
            CloudWriteOutcome.Success(
                targetUri = createdUri,
                displayName = candidateName,
                versioned = true
            )
        } catch (err: Throwable) {
            storage.deleteDocument(createdUri)
            CloudWriteOutcome.Failure(cause = err, previousBackupPreserved = true)
        }
    }

    /** A versioned backup, reduced to the three facts the retention rule needs. Pure on purpose. */
    data class VersionedBackupRef(
        val uriString: String,
        val displayName: String,
        val lastModifiedMillis: Long
    )

    /**
     * Which files the retention rule wants gone. Newest first, ties broken by name so the result is
     * deterministic; the file that was just written is never in the list even if it is somehow the
     * oldest (a clock that jumped backwards must not delete the backup we just verified).
     */
    fun selectVersionedBackupsToDelete(
        entries: List<VersionedBackupRef>,
        keepUriString: String?,
        max: Int = MAX_VERSIONED_BACKUPS
    ): List<String> {
        val versioned = entries
            .filter { isAppManagedVersionedBackupName(it.displayName) }
            .sortedWith(
                compareByDescending<VersionedBackupRef> { it.lastModifiedMillis }
                    .thenByDescending { it.displayName }
            )
        if (versioned.size <= max) return emptyList()
        // The file that was just written is never a candidate — even when a clock that jumped
        // backwards makes it look like the oldest on Drive. It keeps its slot, so the *other*
        // oldest files have to give theirs up, or the folder would quietly grow past the limit.
        val kept = versioned.count { it.uriString == keepUriString }
        val survivors = (max - kept).coerceAtLeast(0)
        return versioned
            .filter { it.uriString != keepUriString }
            .drop(survivors)
            .map { it.uriString }
    }

    private fun pruneOldVersionedBackups(
        storage: BackupDocumentStorage,
        treeUri: Uri,
        keepUri: Uri
    ) {
        val refs = storage.listChildDocuments(treeUri).map { doc ->
            VersionedBackupRef(
                uriString = doc.uri.toString(),
                displayName = doc.displayName,
                lastModifiedMillis = doc.lastModifiedMillis
            )
        }
        selectVersionedBackupsToDelete(refs, keepUri.toString()).forEach { uriString ->
            storage.deleteDocument(Uri.parse(uriString))
        }
    }

    private fun writeSingleDocumentWithRollback(
        storage: BackupDocumentStorage,
        docUri: Uri,
        payloadBytes: ByteArray
    ): CloudWriteOutcome {
        val previousValidBytes = storage.readBoundedBytes(docUri, BackupManager.MAX_ENCRYPTED_BACKUP_BYTES)
            ?.takeIf { it.isNotEmpty() }

        return try {
            val out = storage.openWriteStream(docUri, "wt")
                ?: throw IOException("Permission to linked backup file expired. Please re-link.")
            out.use { stream ->
                stream.write(payloadBytes)
                stream.flush()
            }
            if (!verifyWrittenBackup(storage, docUri, payloadBytes)) {
                throw IOException("Backup write verification failed after writing to destination.")
            }
            CloudWriteOutcome.Success(
                targetUri = docUri,
                displayName = null,
                versioned = false
            )
        } catch (err: Throwable) {
            var preserved = previousValidBytes == null
            if (previousValidBytes != null) {
                preserved = runCatching {
                    val rollbackOut = storage.openWriteStream(docUri, "wt")
                        ?: throw IOException("Unable to reopen linked file for rollback.")
                    rollbackOut.use { stream ->
                        stream.write(previousValidBytes)
                        stream.flush()
                    }
                    true
                }.getOrDefault(false)
            }
            CloudWriteOutcome.Failure(cause = err, previousBackupPreserved = preserved)
        }
    }
}

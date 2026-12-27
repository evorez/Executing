package `in`.evorez.executing.platform.export

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import `in`.evorez.executing.data.backup.AndroidBackupDocumentStorage
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.domain.engine.GeneratedMarkdownDocument
import `in`.evorez.executing.domain.engine.MarkdownExportEngine
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface MarkdownSafWriteOutcome {
    data class Success(
        val writtenCount: Int,
        val skippedUnchangedCount: Int,
        val preservedExternalEditCount: Int,
        val copiedAudioCount: Int,
        val updatedManifestJson: String
    ) : MarkdownSafWriteOutcome

    data class PermissionRevoked(val message: String) : MarkdownSafWriteOutcome
    data class Failure(val message: String) : MarkdownSafWriteOutcome
}

/**
 * SAF folder writer creating `EXECUTING/{Daily,Journal,Weekly,Monthly,Attachments}/`
 * with content-hash deduplication and non-destructive external-edit conflict protection.
 */
object MarkdownSafStorage {
    private val manifestJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private const val ROOT_FOLDER = "EXECUTING"
    private const val ATTACHMENTS_FOLDER = "Attachments"

    fun decodeManifest(raw: String): MutableMap<String, String> {
        if (raw.isBlank()) return linkedMapOf()
        return runCatching {
            manifestJson.decodeFromString<Map<String, String>>(raw).toMutableMap()
        }.getOrDefault(linkedMapOf())
    }

    fun encodeManifest(map: Map<String, String>): String {
        val bounded = if (map.size <= 400) map else map.entries.toList().takeLast(400).associate { it.key to it.value }
        return manifestJson.encodeToString(bounded)
    }

    fun writeDocumentsToSafTree(
        context: Context,
        treeUri: Uri,
        documents: List<GeneratedMarkdownDocument>,
        existingManifestJson: String
    ): MarkdownSafWriteOutcome {
        val storage = AndroidBackupDocumentStorage(context)
        if (!storage.verifyAccess(treeUri)) {
            return MarkdownSafWriteOutcome.PermissionRevoked(
                "Folder access was revoked or moved. Re-select your Markdown export folder."
            )
        }

        val resolver = context.contentResolver
        return try {
            val rootDocUri = ensureSubfolder(resolver, treeUri, treeUri, ROOT_FOLDER)
                ?: return MarkdownSafWriteOutcome.Failure("Unable to create EXECUTING folder.")
            val manifest = decodeManifest(existingManifestJson)
            var written = 0
            var skipped = 0
            var preserved = 0
            var copiedAudio = 0

            val folderCache = linkedMapOf<String, Uri>()
            val allReferencedAudio = linkedMapOf<String, VoiceJournalAttachmentEntity>()

            documents.forEach { doc ->
                val folderUri = folderCache.getOrPut(doc.folderName) {
                    ensureSubfolder(resolver, treeUri, rootDocUri, doc.folderName)
                        ?: error("Unable to create ${doc.folderName} subfolder.")
                }
                val children = listFolderChildren(resolver, treeUri, folderUri)
                val existing = children[doc.fileName]
                val newHash = doc.sha256
                val lastKnownHash = manifest[doc.relativePath]

                if (existing != null) {
                    val existingBytes = storage.readBoundedBytes(existing, 2L * 1024L * 1024L)
                    val existingHash = existingBytes?.let { MarkdownExportEngine.sha256Hex(String(it, Charsets.UTF_8)) }
                    when {
                        existingHash == newHash -> {
                            skipped++
                        }
                        lastKnownHash != null && existingHash == lastKnownHash -> {
                            writeTextToUri(resolver, existing, doc.content)
                            manifest[doc.relativePath] = newHash
                            written++
                        }
                        else -> {
                            // External edit detected — never overwrite user's Obsidian edits!
                            val conflictName = doc.fileName.removeSuffix(".md") + " (executing-sync).md"
                            val conflictUri = children[conflictName]
                                ?: DocumentsContract.createDocument(resolver, folderUri, "text/markdown", conflictName)
                            if (conflictUri != null) {
                                writeTextToUri(resolver, conflictUri, doc.content)
                                manifest["${doc.folderName}/$conflictName"] = newHash
                            }
                            preserved++
                        }
                    }
                } else {
                    val created = DocumentsContract.createDocument(resolver, folderUri, "text/markdown", doc.fileName)
                    if (created != null) {
                        writeTextToUri(resolver, created, doc.content)
                        manifest[doc.relativePath] = newHash
                        written++
                    }
                }

                doc.referencedAttachments.forEach { att ->
                    allReferencedAudio[MarkdownExportEngine.safeAudioExportName(att)] = att
                }
            }

            if (allReferencedAudio.isNotEmpty()) {
                val attFolderUri = ensureSubfolder(resolver, treeUri, rootDocUri, ATTACHMENTS_FOLDER)
                if (attFolderUri != null) {
                    val existingAudio = listFolderChildren(resolver, treeUri, attFolderUri)
                    allReferencedAudio.forEach { (exportName, att) ->
                        if (exportName !in existingAudio) {
                            val bytes = VoiceJournalStorage.readAudioBytes(context, att)
                            if (bytes != null && bytes.isNotEmpty()) {
                                val target = DocumentsContract.createDocument(resolver, attFolderUri, "audio/mp4", exportName)
                                if (target != null) {
                                    resolver.openOutputStream(target, "wt")?.use { out ->
                                        out.write(bytes)
                                        out.flush()
                                    }
                                    copiedAudio++
                                }
                            }
                        }
                    }
                }
            }

            MarkdownSafWriteOutcome.Success(
                writtenCount = written,
                skippedUnchangedCount = skipped,
                preservedExternalEditCount = preserved,
                copiedAudioCount = copiedAudio,
                updatedManifestJson = encodeManifest(manifest)
            )
        } catch (_: SecurityException) {
            MarkdownSafWriteOutcome.PermissionRevoked(
                "Folder permission was revoked by Android. Please select the folder again."
            )
        } catch (t: Throwable) {
            MarkdownSafWriteOutcome.Failure(t.message ?: "Markdown export failed.")
        }
    }

    private fun ensureSubfolder(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentUri: Uri,
        folderName: String
    ): Uri? {
        val parentDocId = if (parentUri == treeUri) {
            DocumentsContract.getTreeDocumentId(treeUri)
        } else {
            DocumentsContract.getDocumentId(parentUri)
        }
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val existing = listFolderChildren(resolver, treeUri, parentDocUri)[folderName]
        if (existing != null) return existing
        return DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            folderName
        )
    }

    private fun listFolderChildren(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        folderDocUri: Uri
    ): Map<String, Uri> {
        val folderDocId = if (folderDocUri == treeUri) {
            DocumentsContract.getTreeDocumentId(treeUri)
        } else {
            DocumentsContract.getDocumentId(folderDocUri)
        }
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderDocId)
        val out = linkedMapOf<String, Uri>()
        runCatching {
            resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                ),
                null,
                null,
                null
            )?.use { c ->
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (c.moveToNext()) {
                    val id = if (idIdx >= 0) c.getString(idIdx) else null
                    val name = if (nameIdx >= 0) c.getString(nameIdx) else null
                    if (!id.isNullOrBlank() && !name.isNullOrBlank()) {
                        out[name] = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    }
                }
            }
        }
        return out
    }

    private fun writeTextToUri(resolver: android.content.ContentResolver, uri: Uri, text: String) {
        resolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: resolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("Cannot write to export file.")
    }
}

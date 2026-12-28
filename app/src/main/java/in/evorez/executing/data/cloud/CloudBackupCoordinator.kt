package `in`.evorez.executing.data.cloud

import android.content.Context
import `in`.evorez.executing.R
import android.os.Build
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.model.CloudAccountExtensionSettings
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary
import `in`.evorez.executing.domain.model.CloudBackupSyncStatus
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.security.MessageDigest

sealed class CloudDiscoveryOutcome {
    data class Found(val generations: List<CloudBackupGenerationSummary>) : CloudDiscoveryOutcome()
    data object Empty : CloudDiscoveryOutcome()
    data class Failed(val error: RemoteCloudError) : CloudDiscoveryOutcome()
}

sealed class CloudBackupOutcome {
    data class Uploaded(
        val generation: CloudBackupGenerationSummary,
        val activeGenerations: List<CloudBackupGenerationSummary>
    ) : CloudBackupOutcome()
    data class SkippedDuplicate(val existingGeneration: CloudBackupGenerationSummary?) : CloudBackupOutcome()
    data object BlockedEmptyDatabase : CloudBackupOutcome()
    data object PasswordRequiredForEncryptedMode : CloudBackupOutcome()
    data class Failed(val error: RemoteCloudError) : CloudBackupOutcome()
}

sealed class CloudRestoreOutcome {
    data class Success(val preview: BackupPreview) : CloudRestoreOutcome()
    data class PasswordRequired(val generation: CloudBackupGenerationSummary) : CloudRestoreOutcome()
    data class WrongPassword(val message: String) : CloudRestoreOutcome()
    data class Corrupted(val message: String) : CloudRestoreOutcome()
    data class Failed(val error: RemoteCloudError) : CloudRestoreOutcome()
}

object CloudBackupCoordinator {

    private val cloudSyncMutex = Mutex()

    suspend fun discoverBackups(
        accessToken: String,
        accountKey: String,
        remoteStorage: CloudBackupRemoteStorage
    ): CloudDiscoveryOutcome {
        return when (val res = remoteStorage.listBackups(accessToken, accountKey)) {
            is RemoteCloudResult.Failure -> CloudDiscoveryOutcome.Failed(res.error)
            is RemoteCloudResult.Success -> {
                if (res.value.isEmpty()) CloudDiscoveryOutcome.Empty
                else CloudDiscoveryOutcome.Found(res.value)
            }
        }
    }

    suspend fun performBackup(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        remoteStorage: CloudBackupRemoteStorage,
        accessToken: String,
        accountKey: String,
        mode: CloudBackupEncryptionMode,
        passwordChars: CharArray? = null,
        includeVoiceAudio: Boolean = false,
        force: Boolean = false,
        context: Context? = null,
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector()
    ): CloudBackupOutcome = cloudSyncMutex.withLock {
        val cleanKey = accountKey.trim()
        if (cleanKey.isBlank()) {
            return@withLock CloudBackupOutcome.Failed(RemoteCloudError.Unauthorized())
        }
        val settings = prefs.getSnapshot()
        val cloud = settings.cloudAccountV1

        if (!BackupManager.hasPopulatedDatabase(db)) {
            return@withLock CloudBackupOutcome.BlockedEmptyDatabase
        }

        if (mode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED && (passwordChars == null || passwordChars.isEmpty())) {
            return@withLock CloudBackupOutcome.PasswordRequiredForEncryptedMode
        }

        val fingerprint = BackupManager.computeCanonicalContentFingerprint(
            db = db,
            prefs = prefs,
            fieldProtector = fieldProtector,
            includeVoiceAudio = includeVoiceAudio,
            context = context
        )

        val existingListRes = remoteStorage.listBackups(accessToken, cleanKey)
        val existingRemote = when (existingListRes) {
            is RemoteCloudResult.Success -> existingListRes.value
            is RemoteCloudResult.Failure -> return@withLock CloudBackupOutcome.Failed(existingListRes.error)
        }

        val existingCurrent = existingRemote.firstOrNull { it.fileId == cloud.lastCloudBackupFileId }
        if (!force &&
            fingerprint == cloud.lastCloudBackupPayloadDigest &&
            mode.name == cloud.lastCloudBackupModeUsed &&
            includeVoiceAudio == cloud.lastCloudBackupVoiceIncluded &&
            existingCurrent != null
        ) {
            return@withLock CloudBackupOutcome.SkippedDuplicate(existingCurrent)
        }

        val exportedAt = System.currentTimeMillis()
        val plainJson = BackupManager.createBackupJson(
            db = db,
            prefs = prefs,
            fieldProtector = fieldProtector,
            includeVoiceAudio = includeVoiceAudio,
            context = context
        )
        val validation = BackupManager.validateAndPreview(plainJson)
        if (validation !is BackupValidationResult.Valid) {
            val reason = (validation as? BackupValidationResult.Invalid)?.reason ?: "Backup validation failed."
            return@withLock CloudBackupOutcome.Failed(RemoteCloudError.Rejected(reason))
        }

        val payloadText = when (mode) {
            CloudBackupEncryptionMode.STANDARD -> plainJson
            CloudBackupEncryptionMode.PASSWORD_ENCRYPTED -> {
                val pwdCopy = passwordChars!!.copyOf()
                try {
                    PortableEncryptedBackupEngine.encrypt(
                        plaintextJson = plainJson,
                        passwordChars = pwdCopy
                    )
                } finally {
                    pwdCopy.fill('\u0000')
                    passwordChars.fill('\u0000')
                }
            }
        }
        val payloadBytes = payloadText.toByteArray(Charsets.UTF_8)
        val sha256Hex = sha256Hex(payloadBytes)

        // Sprint 1 (§Change 3): crash-window duplicate protection.
        // An earlier run may have uploaded this exact content and then died (kill / OOM / reboot)
        // before persisting state, leaving lastCloudBackupFileId pointing at an older snapshot.
        // The uploaded snapshot carries the plaintext content digest, so the retry recognises it
        // and repairs local state instead of uploading the same backup a second time.
        if (!force) {
            val alreadyOnDrive = existingRemote.firstOrNull { generation ->
                generation.accountKey == cleanKey &&
                    generation.encryptionMode == mode &&
                    (
                        generation.contentDigest == fingerprint ||
                            (mode == CloudBackupEncryptionMode.STANDARD && generation.sha256Hex == sha256Hex)
                        )
            }
            if (alreadyOnDrive != null) {
                prefs.update { cur ->
                    cur.copy(
                        cloudAccountV1 = cur.cloudAccountV1.copy(
                            lastCloudBackupAtMillis = alreadyOnDrive.exportedAtMillis,
                            lastCloudBackupSizeBytes = alreadyOnDrive.sizeBytes,
                            lastCloudBackupFileId = alreadyOnDrive.fileId,
                            lastCloudBackupPayloadDigest = fingerprint,
                            lastCloudBackupModeUsed = mode.name,
                            lastCloudBackupVoiceIncluded = includeVoiceAudio,
                            lastCloudStatus = CloudBackupSyncStatus.SYNCED.name,
                            lastCloudStatusMessage = statusText(context, R.string.cloud_msg_already_backed_up)
                        ).withGenerations(existingRemote)
                    )
                }
                return@withLock CloudBackupOutcome.SkippedDuplicate(alreadyOnDrive)
            }
        }
        val md5Hex = md5Hex(payloadBytes)
        val ext = if (mode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) "execbak" else "json"
        val mime = if (mode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) "application/octet-stream" else "application/json"
        val fileName = "executing_cloud_${cleanKey.take(8)}_${exportedAt}.$ext"
        val deviceLabel = runCatching { "${Build.MANUFACTURER} ${Build.MODEL}".trim() }
            .getOrDefault("Android")
            .ifBlank { "Android" }

        val metadata = CloudBackupUploadMetadata(
            accountKey = cleanKey,
            encryptionMode = mode,
            schemaVersion = validation.preview.schemaVersion,
            exportedAtMillis = exportedAt,
            sha256Hex = sha256Hex,
            habitCount = validation.preview.habitCount,
            journalCount = validation.preview.journalCount,
            voiceAttachmentCount = validation.preview.voiceAttachmentCount,
            deviceLabel = deviceLabel,
            contentDigest = fingerprint
        )

        val preUploadCloud = prefs.getSnapshot().cloudAccountV1
        if (wasSignedInToTargetAccount(cloud, cleanKey) && !isStillAuthorizedForTargetAccount(preUploadCloud, cleanKey)) {
            return@withLock CloudBackupOutcome.Failed(
                RemoteCloudError.InsufficientDriveConsent("Google account changed or disconnected during backup.")
            )
        }

        val uploaded = when (val up = remoteStorage.uploadBackup(accessToken, fileName, mime, payloadBytes, metadata)) {
            is RemoteCloudResult.Failure -> return@withLock CloudBackupOutcome.Failed(up.error)
            is RemoteCloudResult.Success -> up.value
        }

        val postUploadCloud = prefs.getSnapshot().cloudAccountV1
        if (wasSignedInToTargetAccount(cloud, cleanKey) && !isStillAuthorizedForTargetAccount(postUploadCloud, cleanKey)) {
            runCatching { remoteStorage.deleteBackup(accessToken, uploaded.fileId) }
            return@withLock CloudBackupOutcome.Failed(
                RemoteCloudError.InsufficientDriveConsent("Google account changed or disconnected before backup finalized.")
            )
        }

        // Verify uploaded snapshot integrity before pruning any older snapshot
        val sizeMismatch = uploaded.sizeBytes > 0L && uploaded.sizeBytes != payloadBytes.size.toLong()
        val md5Mismatch = uploaded.md5Checksum.isNotBlank() && !uploaded.md5Checksum.equals(md5Hex, ignoreCase = true)
        if (sizeMismatch || md5Mismatch) {
            runCatching { remoteStorage.deleteBackup(accessToken, uploaded.fileId) }
            return@withLock CloudBackupOutcome.Failed(
                RemoteCloudError.Rejected("Cloud upload verification mismatch; existing cloud snapshots were preserved.")
            )
        }

        val enrichedUploaded = uploaded.copy(
            exportedAtMillis = exportedAt,
            sizeBytes = if (uploaded.sizeBytes > 0L) uploaded.sizeBytes else payloadBytes.size.toLong(),
            encryptionMode = mode,
            sha256Hex = sha256Hex,
            habitCount = validation.preview.habitCount,
            journalCount = validation.preview.journalCount,
            voiceAttachmentCount = validation.preview.voiceAttachmentCount,
            deviceLabel = deviceLabel,
            accountKey = cleanKey
        )

        // Safe encryption-mode switch: if user upgraded to Mode B, purge earlier unencrypted Mode A snapshots
        val afterModeCleanup = if (mode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) {
            existingRemote.filter { old ->
                if (old.encryptionMode == CloudBackupEncryptionMode.STANDARD && old.fileId != enrichedUploaded.fileId) {
                    remoteStorage.deleteBackup(accessToken, old.fileId) is RemoteCloudResult.Failure
                } else {
                    true
                }
            }
        } else {
            existingRemote
        }

        val combined = (listOf(enrichedUploaded) + afterModeCleanup.filter { it.fileId != enrichedUploaded.fileId })
            .sortedByDescending { it.displayTimestampMillis }
        val retained = combined.take(CloudAccountExtensionSettings.MAX_CLOUD_GENERATIONS)
        val toPrune = combined.drop(CloudAccountExtensionSettings.MAX_CLOUD_GENERATIONS)
        toPrune.forEach { old ->
            runCatching { remoteStorage.deleteBackup(accessToken, old.fileId) }
        }

        prefs.update { cur ->
            cur.copy(
                cloudAccountV1 = cur.cloudAccountV1.copy(
                    lastCloudBackupAtMillis = exportedAt,
                    lastCloudBackupSizeBytes = enrichedUploaded.sizeBytes,
                    lastCloudBackupFileId = enrichedUploaded.fileId,
                    lastCloudBackupPayloadDigest = fingerprint,
                    lastCloudBackupModeUsed = mode.name,
                    lastCloudBackupVoiceIncluded = includeVoiceAudio,
                    lastCloudStatus = CloudBackupSyncStatus.SYNCED.name,
                    lastCloudStatusMessage = statusText(context, R.string.cloud_msg_backed_up_securely)
                ).withGenerations(retained)
            )
        }

        CloudBackupOutcome.Uploaded(enrichedUploaded, retained)
    }

    suspend fun restoreFromCloud(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        remoteStorage: CloudBackupRemoteStorage,
        accessToken: String,
        generation: CloudBackupGenerationSummary,
        passwordChars: CharArray? = null,
        context: Context? = null,
        journalFile: File? = context?.let { BackupManager.defaultRestoreJournalFile(it) },
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector(),
        journalCryptoEngine: SelectiveCryptoEngine? = BackupManager.defaultJournalCryptoEngineOrNull()
    ): CloudRestoreOutcome = cloudSyncMutex.withLock {
        CloudBackupChangeObserver.runSuppressed {
            restoreFromCloudLocked(
                db = db,
                prefs = prefs,
                remoteStorage = remoteStorage,
                accessToken = accessToken,
                generation = generation,
                passwordChars = passwordChars,
                context = context,
                journalFile = journalFile,
                fieldProtector = fieldProtector,
                journalCryptoEngine = journalCryptoEngine
            )
        }
    }

    private suspend fun restoreFromCloudLocked(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        remoteStorage: CloudBackupRemoteStorage,
        accessToken: String,
        generation: CloudBackupGenerationSummary,
        passwordChars: CharArray?,
        context: Context?,
        journalFile: File?,
        fieldProtector: SelectiveFieldProtector,
        journalCryptoEngine: SelectiveCryptoEngine?
    ): CloudRestoreOutcome {
        val downloaded = when (val dl = remoteStorage.downloadBackup(accessToken, generation.fileId)) {
            is RemoteCloudResult.Failure -> return CloudRestoreOutcome.Failed(dl.error)
            is RemoteCloudResult.Success -> dl.value
        }

        if (generation.sha256Hex.isNotBlank()) {
            val actualSha = sha256Hex(downloaded)
            if (!actualSha.equals(generation.sha256Hex, ignoreCase = true)) {
                return CloudRestoreOutcome.Corrupted(
                    "Downloaded cloud backup failed SHA-256 integrity verification. Local data was untouched."
                )
            }
        }

        val rawText = String(downloaded, Charsets.UTF_8)
        when (BackupManager.inspectBackupFormat(rawText)) {
            BackupInputFormat.ENCRYPTED_PORTABLE -> {
                if (passwordChars == null || passwordChars.isEmpty()) {
                    return CloudRestoreOutcome.PasswordRequired(generation)
                }
                val pwdCopy = passwordChars.copyOf()
                val decPreview = BackupManager.validateAndDecryptEncryptedBackup(rawText, pwdCopy)
                if (decPreview.isFailure) {
                    passwordChars.fill('\u0000')
                    val err = decPreview.exceptionOrNull()
                    val msg = err?.message ?: "Incorrect backup password or corrupted file."
                    return if (msg.contains("password", ignoreCase = true) ||
                        msg.contains("AEAD", ignoreCase = true) ||
                        msg.contains("decrypt", ignoreCase = true) ||
                        msg.contains("authentication", ignoreCase = true)
                    ) {
                        CloudRestoreOutcome.WrongPassword("Incorrect backup password. Local data was untouched.")
                    } else {
                        CloudRestoreOutcome.Corrupted(msg)
                    }
                }
                val restorePwdCopy = passwordChars.copyOf()
                val res = BackupManager.restoreFromEncryptedBackup(
                    rawEnvelopeText = rawText,
                    passwordChars = restorePwdCopy,
                    db = db,
                    prefs = prefs,
                    journalFile = journalFile,
                    fieldProtector = fieldProtector,
                    journalCryptoEngine = journalCryptoEngine,
                    context = context
                )
                passwordChars.fill('\u0000')
                return res.fold(
                    onSuccess = { preview ->
                        markRestoreCompleted(prefs, generation, preview, context)
                        CloudRestoreOutcome.Success(preview)
                    },
                    onFailure = { err ->
                        CloudRestoreOutcome.Corrupted(err.message ?: "Restore failed safely.")
                    }
                )
            }
            BackupInputFormat.PLAINTEXT_JSON -> {
                val validation = BackupManager.validateAndPreview(rawText)
                if (validation is BackupValidationResult.Invalid) {
                    return CloudRestoreOutcome.Corrupted(validation.reason)
                }
                val res = BackupManager.restoreFromJson(
                    rawJson = rawText,
                    db = db,
                    prefs = prefs,
                    journalFile = journalFile,
                    fieldProtector = fieldProtector,
                    journalCryptoEngine = journalCryptoEngine,
                    context = context
                )
                return res.fold(
                    onSuccess = { preview ->
                        markRestoreCompleted(prefs, generation, preview, context)
                        CloudRestoreOutcome.Success(preview)
                    },
                    onFailure = { err ->
                        CloudRestoreOutcome.Corrupted(err.message ?: "Restore failed safely.")
                    }
                )
            }
            BackupInputFormat.UNKNOWN -> {
                return CloudRestoreOutcome.Corrupted(
                    "Unrecognized cloud backup format. Local data was untouched."
                )
            }
        }
    }

    suspend fun deleteAllCloudBackups(
        prefs: PreferencesRepository,
        remoteStorage: CloudBackupRemoteStorage,
        accessToken: String,
        accountKey: String,
        context: Context? = null
    ): RemoteCloudResult<Int> = cloudSyncMutex.withLock {
        val listRes = remoteStorage.listBackups(accessToken, accountKey)
        val files = when (listRes) {
            is RemoteCloudResult.Failure -> return@withLock listRes
            is RemoteCloudResult.Success -> listRes.value
        }
        var deletedCount = 0
        for (file in files) {
            when (val del = remoteStorage.deleteBackup(accessToken, file.fileId)) {
                is RemoteCloudResult.Failure -> return@withLock del
                is RemoteCloudResult.Success -> deletedCount++
            }
        }
        prefs.update { cur ->
            cur.copy(
                cloudAccountV1 = cur.cloudAccountV1.copy(
                    lastCloudBackupAtMillis = 0L,
                    lastCloudBackupSizeBytes = 0L,
                    lastCloudBackupFileId = "",
                    lastCloudBackupPayloadDigest = "",
                    lastCloudStatus = CloudBackupSyncStatus.IDLE.name,
                    lastCloudStatusMessage = statusText(context, R.string.cloud_msg_cloud_backups_deleted)
                ).withGenerations(emptyList())
            )
        }
        RemoteCloudResult.Success(deletedCount)
    }

    private suspend fun markRestoreCompleted(
        prefs: PreferencesRepository,
        generation: CloudBackupGenerationSummary,
        preview: BackupPreview,
        context: Context?
    ) {
        val isPasswordEncrypted = generation.encryptionMode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED
        prefs.update { cur ->
            cur.copy(
                onboardingCompleted = true,
                cloudAccountV1 = cur.cloudAccountV1.copy(
                    encryptionMode = generation.encryptionMode.name,
                    unattendedPasswordConsentGranted = if (isPasswordEncrypted) {
                        false
                    } else {
                        cur.cloudAccountV1.unattendedPasswordConsentGranted
                    },
                    lastCloudBackupAtMillis = generation.displayTimestampMillis,
                    lastCloudBackupSizeBytes = generation.sizeBytes,
                    lastCloudBackupFileId = generation.fileId,
                    lastCloudBackupPayloadDigest = "",
                    lastCloudBackupModeUsed = generation.encryptionMode.name,
                    lastCloudStatus = CloudBackupSyncStatus.SYNCED.name,
                    lastCloudStatusMessage = statusText(
                        context,
                        R.string.cloud_msg_restored_summary_short,
                        preview.habitCount,
                        preview.journalCount
                    )
                )
            )
        }
    }

    private fun wasSignedInToTargetAccount(
        initial: CloudAccountExtensionSettings,
        targetKey: String
    ): Boolean = initial.isSignedIn && initial.signedInAccountKey == targetKey

    private fun isStillAuthorizedForTargetAccount(
        current: CloudAccountExtensionSettings,
        targetKey: String
    ): Boolean = current.isSignedIn && current.signedInAccountKey == targetKey && current.driveAuthorized

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun md5Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }

    /**
     * Resolves a status string from resources. The coordinator is also driven from JVM tests that
     * pass no Context; there the text is simply not produced instead of a hardcoded English copy.
     */
    private fun statusText(context: Context?, resId: Int, vararg args: Any): String =
        context?.getString(resId, *args).orEmpty()
}

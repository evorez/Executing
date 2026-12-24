package `in`.evorez.executing.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class CloudBackupEncryptionMode {
    STANDARD,
    PASSWORD_ENCRYPTED;

    companion object {
        fun fromId(raw: String): CloudBackupEncryptionMode =
            runCatching { valueOf(raw.trim().uppercase()) }.getOrDefault(STANDARD)
    }
}

enum class CloudBackupSyncStatus {
    NOT_CONFIGURED,
    LOCAL_ONLY,
    DRIVE_NOT_CONNECTED,
    IDLE,
    CHECKING,
    BACKING_UP,
    RESTORING,
    WAITING_NETWORK,
    PASSWORD_REQUIRED,
    SYNCED,
    FAILED;

    companion object {
        fun fromId(raw: String): CloudBackupSyncStatus =
            runCatching { valueOf(raw.trim().uppercase()) }.getOrDefault(NOT_CONFIGURED)
    }
}

@Serializable
data class GoogleAccountProfile(
    val accountKey: String = "",
    val email: String = "",
    val displayName: String = "",
    val givenName: String = "",
    val photoUrl: String = "",
    val cachedPhotoPath: String = "",
    val signedInAtMillis: Long = 0L
) {
    val isSignedIn: Boolean
        get() = accountKey.isNotBlank() && email.isNotBlank()

    val effectiveDisplayName: String
        get() = displayName.ifBlank { givenName }.ifBlank { email.substringBefore('@') }.ifBlank { "Google Account" }
}

@Serializable
data class CloudBackupGenerationSummary(
    val fileId: String,
    val fileName: String,
    val exportedAtMillis: Long = 0L,
    val modifiedAtMillis: Long = 0L,
    val sizeBytes: Long = 0L,
    val encryptionMode: CloudBackupEncryptionMode = CloudBackupEncryptionMode.STANDARD,
    val schemaVersion: Int = 8,
    val sha256Hex: String = "",
    val md5Checksum: String = "",
    val habitCount: Int = 0,
    val journalCount: Int = 0,
    val voiceAttachmentCount: Int = 0,
    val deviceLabel: String = "",
    val accountKey: String = "",
    /** Plaintext content digest recorded in Drive appProperties (empty for legacy snapshots). */
    val contentDigest: String = ""
) {
    val displayTimestampMillis: Long
        get() = if (exportedAtMillis > 0L) exportedAtMillis else modifiedAtMillis
}

/**
 * Nested settings extension for Google Account sign-in metadata and Google Drive appDataFolder
 * backup preferences. Stored on [in.evorez.executing.data.preferences.AppSettings] as a single
 * field to keep constructor slots compact and scrubbed cleanly from portable exports.
 *
 * SECURITY INVARIANT: Never stores OAuth access tokens, refresh tokens, ID tokens, or plaintext
 * backup passwords.
 */
@Serializable
data class CloudAccountExtensionSettings(
    val signedInAccountKey: String = "",
    val signedInEmail: String = "",
    val signedInDisplayName: String = "",
    val signedInGivenName: String = "",
    val signedInPhotoUrl: String = "",
    val cachedPhotoPath: String = "",
    val signedInAtMillis: Long = 0L,
    val lastBoundAccountKey: String = "",
    val driveAuthorized: Boolean = false,
    val autoCloudBackupEnabled: Boolean = false,
    val dailyScheduleEnabled: Boolean = true,
    val changeTriggeredBackupEnabled: Boolean = true,
    val wifiOnlyBackup: Boolean = false,
    val encryptionMode: String = CloudBackupEncryptionMode.STANDARD.name,
    val unattendedPasswordConsentGranted: Boolean = false,
    val lastCloudBackupAtMillis: Long = 0L,
    val lastCloudBackupSizeBytes: Long = 0L,
    val lastCloudBackupFileId: String = "",
    val lastCloudBackupPayloadDigest: String = "",
    val lastCloudBackupModeUsed: String = "",
    val lastCloudBackupVoiceIncluded: Boolean = false,
    val lastCloudStatus: String = CloudBackupSyncStatus.NOT_CONFIGURED.name,
    val lastCloudStatusMessage: String = "",
    val cachedGenerationsJson: String = "[]",
    val unconfiguredAuthBypassed: Boolean = false
) {
    val isSignedIn: Boolean
        get() = signedInAccountKey.isNotBlank() && signedInEmail.isNotBlank()

    fun toProfileOrNull(): GoogleAccountProfile? = if (!isSignedIn) {
        null
    } else {
        GoogleAccountProfile(
            accountKey = signedInAccountKey,
            email = signedInEmail,
            displayName = signedInDisplayName,
            givenName = signedInGivenName,
            photoUrl = signedInPhotoUrl,
            cachedPhotoPath = cachedPhotoPath,
            signedInAtMillis = signedInAtMillis
        )
    }

    fun encryptionModeEnum(): CloudBackupEncryptionMode = CloudBackupEncryptionMode.fromId(encryptionMode)

    fun syncStatusEnum(): CloudBackupSyncStatus = CloudBackupSyncStatus.fromId(lastCloudStatus)

    fun parsedGenerations(): List<CloudBackupGenerationSummary> {
        if (cachedGenerationsJson.isBlank()) return emptyList()
        return runCatching {
            cloudJson.decodeFromString<List<CloudBackupGenerationSummary>>(cachedGenerationsJson)
        }.getOrDefault(emptyList())
    }

    fun withGenerations(generations: List<CloudBackupGenerationSummary>): CloudAccountExtensionSettings =
        copy(
            cachedGenerationsJson = runCatching {
                cloudJson.encodeToString(generations.take(MAX_CLOUD_GENERATIONS))
            }.getOrDefault("[]")
        )

    fun clearedAccountMetadata(preserveUnconfiguredBypass: Boolean = false): CloudAccountExtensionSettings =
        CloudAccountExtensionSettings(
            lastBoundAccountKey = lastBoundAccountKey.ifBlank { signedInAccountKey },
            unconfiguredAuthBypassed = preserveUnconfiguredBypass && unconfiguredAuthBypassed
        )

    companion object {
        const val MAX_CLOUD_GENERATIONS = 3
        private val cloudJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}

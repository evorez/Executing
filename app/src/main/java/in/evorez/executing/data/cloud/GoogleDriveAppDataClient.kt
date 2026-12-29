package `in`.evorez.executing.data.cloud

import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.time.Instant
import java.util.UUID

sealed class RemoteCloudError {
    /** Every failure carries a human-readable reason; callers put it in the status line. */
    abstract val message: String

    data class Unauthorized(override val message: String = "Google authorization expired.") : RemoteCloudError()
    data class InsufficientDriveConsent(override val message: String = "Google Drive permission was revoked or not granted.") : RemoteCloudError()
    data class QuotaExceeded(override val message: String = "Google Drive storage quota is full.") : RemoteCloudError()
    data class NotFound(override val message: String = "Cloud backup file was not found.") : RemoteCloudError()
    data class NetworkOrTransient(override val message: String) : RemoteCloudError()
    data class Rejected(override val message: String) : RemoteCloudError()
}

sealed class RemoteCloudResult<out T> {
    data class Success<T>(val value: T) : RemoteCloudResult<T>()
    data class Failure(val error: RemoteCloudError) : RemoteCloudResult<Nothing>()
}

data class CloudBackupUploadMetadata(
    val accountKey: String,
    val encryptionMode: CloudBackupEncryptionMode,
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val sha256Hex: String,
    val habitCount: Int,
    val journalCount: Int,
    val voiceAttachmentCount: Int,
    val deviceLabel: String,
    /**
     * Canonical digest of the plaintext content behind this snapshot. It stays identical across
     * devices and encryption modes for the same data, so a retry can detect that an earlier run
     * already uploaded exactly this content even if the process died before saving local state.
     */
    val contentDigest: String = ""
)

interface CloudBackupRemoteStorage {
    suspend fun listBackups(
        accessToken: String,
        accountKey: String
    ): RemoteCloudResult<List<CloudBackupGenerationSummary>>

    suspend fun uploadBackup(
        accessToken: String,
        fileName: String,
        mimeType: String,
        payloadBytes: ByteArray,
        metadata: CloudBackupUploadMetadata
    ): RemoteCloudResult<CloudBackupGenerationSummary>

    suspend fun downloadBackup(
        accessToken: String,
        fileId: String,
        maxBytes: Long = BackupManager.MAX_ENCRYPTED_BACKUP_BYTES
    ): RemoteCloudResult<ByteArray>

    suspend fun deleteBackup(
        accessToken: String,
        fileId: String
    ): RemoteCloudResult<Unit>

    /**
     * Queries the authenticated Drive user's email address when available so callers can verify
     * the granted Drive token actually belongs to the selected Google account.
     */
    suspend fun verifyAccountEmail(accessToken: String): RemoteCloudResult<String?> =
        RemoteCloudResult.Success(null)
}

class HttpGoogleDriveAppDataClient : CloudBackupRemoteStorage {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun listBackups(
        accessToken: String,
        accountKey: String
    ): RemoteCloudResult<List<CloudBackupGenerationSummary>> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext RemoteCloudResult.Failure(RemoteCloudError.Unauthorized())
        }
        val q = URLEncoder.encode(
            "trashed = false and name contains 'executing_cloud_'",
            Charsets.UTF_8.name()
        )
        val fields = URLEncoder.encode(
            "files(id,name,size,md5Checksum,modifiedTime,appProperties)",
            Charsets.UTF_8.name()
        )
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&fields=$fields&orderBy=modifiedTime%20desc&pageSize=25"
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    val errBody = readBoundedText(conn.errorStream, 64 * 1024)
                    return@withContext RemoteCloudResult.Failure(mapHttpError(code, errBody))
                }
                val body = readBoundedText(conn.inputStream, 1024 * 1024)
                val root = json.parseToJsonElement(body).jsonObject
                val files = root["files"]?.jsonArray.orEmpty()
                val parsed = files.mapNotNull { elem ->
                    parseDriveFileSummary(elem.jsonObject, fallbackAccountKey = accountKey)
                }.filter { summary ->
                    summary.accountKey.isBlank() || summary.accountKey == accountKey
                }.sortedByDescending { it.displayTimestampMillis }
                RemoteCloudResult.Success(parsed)
            } finally {
                conn.disconnect()
            }
        } catch (t: Throwable) {
            RemoteCloudResult.Failure(mapNetworkThrowable(t))
        }
    }

    override suspend fun uploadBackup(
        accessToken: String,
        fileName: String,
        mimeType: String,
        payloadBytes: ByteArray,
        metadata: CloudBackupUploadMetadata
    ): RemoteCloudResult<CloudBackupGenerationSummary> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext RemoteCloudResult.Failure(RemoteCloudError.Unauthorized())
        }
        val boundary = "executing_${UUID.randomUUID().toString().replace("-", "")}"
        val metadataJsonObj = buildJsonObject {
            put("name", JsonPrimitive(fileName))
            put("parents", buildJsonArray { add(JsonPrimitive("appDataFolder")) })
            put(
                "appProperties",
                buildJsonObject {
                    put("executingApp", JsonPrimitive("EXECUTING"))
                    put("accountKey", JsonPrimitive(metadata.accountKey.take(80)))
                    put("encryptionMode", JsonPrimitive(metadata.encryptionMode.name))
                    put("schemaVersion", JsonPrimitive(metadata.schemaVersion.toString()))
                    put("exportedAtMillis", JsonPrimitive(metadata.exportedAtMillis.toString()))
                    put("sha256Hex", JsonPrimitive(metadata.sha256Hex.take(80)))
                    put("habitCount", JsonPrimitive(metadata.habitCount.toString()))
                    put("journalCount", JsonPrimitive(metadata.journalCount.toString()))
                    put("voiceCount", JsonPrimitive(metadata.voiceAttachmentCount.toString()))
                    put("deviceLabel", JsonPrimitive(metadata.deviceLabel.take(40)))
                    if (metadata.contentDigest.isNotBlank()) {
                        put("contentDigest", JsonPrimitive(metadata.contentDigest.take(80)))
                    }
                }
            )
        }
        val metadataBytes = json.encodeToString(JsonObject.serializer(), metadataJsonObj).toByteArray(Charsets.UTF_8)
        val fields = URLEncoder.encode(
            "id,name,size,md5Checksum,modifiedTime,appProperties",
            Charsets.UTF_8.name()
        )
        val url = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=$fields"
        try {
            val part1Header = (
                "--$boundary\r\n" +
                    "Content-Type: application/json; charset=UTF-8\r\n\r\n"
                ).toByteArray(Charsets.UTF_8)
            val part2Header = (
                "\r\n--$boundary\r\n" +
                    "Content-Type: $mimeType\r\n\r\n"
                ).toByteArray(Charsets.UTF_8)
            val closing = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
            val totalLen = part1Header.size + metadataBytes.size + part2Header.size + payloadBytes.size + closing.size

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setFixedLengthStreamingMode(totalLen)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }
            try {
                conn.outputStream.use { out ->
                    out.write(part1Header)
                    out.write(metadataBytes)
                    out.write(part2Header)
                    out.write(payloadBytes)
                    out.write(closing)
                    out.flush()
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    val errBody = readBoundedText(conn.errorStream, 64 * 1024)
                    return@withContext RemoteCloudResult.Failure(mapHttpError(code, errBody))
                }
                val respBody = readBoundedText(conn.inputStream, 256 * 1024)
                val obj = json.parseToJsonElement(respBody).jsonObject
                val summary = parseDriveFileSummary(obj, fallbackAccountKey = metadata.accountKey)
                    ?: return@withContext RemoteCloudResult.Failure(
                        RemoteCloudError.Rejected("Google Drive returned invalid upload metadata.")
                    )
                RemoteCloudResult.Success(summary)
            } finally {
                conn.disconnect()
            }
        } catch (t: Throwable) {
            RemoteCloudResult.Failure(mapNetworkThrowable(t))
        }
    }

    override suspend fun downloadBackup(
        accessToken: String,
        fileId: String,
        maxBytes: Long
    ): RemoteCloudResult<ByteArray> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext RemoteCloudResult.Failure(RemoteCloudError.Unauthorized())
        }
        val safeId = URLEncoder.encode(fileId, Charsets.UTF_8.name())
        val url = "https://www.googleapis.com/drive/v3/files/$safeId?alt=media"
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    val errBody = readBoundedText(conn.errorStream, 64 * 1024)
                    return@withContext RemoteCloudResult.Failure(mapHttpError(code, errBody))
                }
                val bytes = readBoundedBytes(conn.inputStream, maxBytes)
                    ?: return@withContext RemoteCloudResult.Failure(
                        RemoteCloudError.Rejected("Cloud backup exceeds the ${maxBytes / (1024L * 1024L)} MB safety limit.")
                    )
                if (bytes.isEmpty()) {
                    return@withContext RemoteCloudResult.Failure(
                        RemoteCloudError.Rejected("Downloaded cloud backup is empty.")
                    )
                }
                RemoteCloudResult.Success(bytes)
            } finally {
                conn.disconnect()
            }
        } catch (t: Throwable) {
            RemoteCloudResult.Failure(mapNetworkThrowable(t))
        }
    }

    override suspend fun deleteBackup(
        accessToken: String,
        fileId: String
    ): RemoteCloudResult<Unit> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext RemoteCloudResult.Failure(RemoteCloudError.Unauthorized())
        }
        val safeId = URLEncoder.encode(fileId, Charsets.UTF_8.name())
        val url = "https://www.googleapis.com/drive/v3/files/$safeId"
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                val code = conn.responseCode
                if (code in 200..299 || code == 404) {
                    RemoteCloudResult.Success(Unit)
                } else {
                    val errBody = readBoundedText(conn.errorStream, 64 * 1024)
                    RemoteCloudResult.Failure(mapHttpError(code, errBody))
                }
            } finally {
                conn.disconnect()
            }
        } catch (t: Throwable) {
            RemoteCloudResult.Failure(mapNetworkThrowable(t))
        }
    }

    override suspend fun verifyAccountEmail(accessToken: String): RemoteCloudResult<String?> =
        withContext(Dispatchers.IO) {
            if (accessToken.isBlank()) {
                return@withContext RemoteCloudResult.Failure(RemoteCloudError.Unauthorized())
            }
            val fields = URLEncoder.encode("user(emailAddress)", Charsets.UTF_8.name())
            val url = "https://www.googleapis.com/drive/v3/about?fields=$fields"
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 12_000
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        val errBody = readBoundedText(conn.errorStream, 64 * 1024)
                        return@withContext RemoteCloudResult.Failure(mapHttpError(code, errBody))
                    }
                    val body = readBoundedText(conn.inputStream, 64 * 1024)
                    val root = json.parseToJsonElement(body).jsonObject
                    val userObj = root["user"] as? JsonObject
                    val email = userObj?.get("emailAddress")?.jsonPrimitive?.contentOrNull?.trim()
                        ?.takeIf { it.isNotBlank() }
                    RemoteCloudResult.Success(email)
                } finally {
                    conn.disconnect()
                }
            } catch (t: Throwable) {
                RemoteCloudResult.Failure(mapNetworkThrowable(t))
            }
        }

    private fun parseDriveFileSummary(
        obj: JsonObject,
        fallbackAccountKey: String
    ): CloudBackupGenerationSummary? {
        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (id.isBlank() || name.isBlank()) return null

        val sizeBytes = obj["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            ?: obj["size"]?.jsonPrimitive?.longOrNull
            ?: 0L
        val md5 = obj["md5Checksum"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val modifiedIso = obj["modifiedTime"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val modifiedMillis = runCatching { Instant.parse(modifiedIso).toEpochMilli() }.getOrDefault(0L)
        val props = obj["appProperties"] as? JsonObject

        val modeRaw = props?.get("encryptionMode")?.jsonPrimitive?.contentOrNull
            ?: if (name.endsWith(".execbak", ignoreCase = true)) {
                CloudBackupEncryptionMode.PASSWORD_ENCRYPTED.name
            } else {
                CloudBackupEncryptionMode.STANDARD.name
            }
        val exportedAt = props?.get("exportedAtMillis")?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: modifiedMillis
        val schemaVersion = props?.get("schemaVersion")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 2
        val sha256 = props?.get("sha256Hex")?.jsonPrimitive?.contentOrNull.orEmpty()
        val habits = props?.get("habitCount")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
        val journals = props?.get("journalCount")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
        val voice = props?.get("voiceCount")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
        val device = props?.get("deviceLabel")?.jsonPrimitive?.contentOrNull.orEmpty()
        val contentDigest = props?.get("contentDigest")?.jsonPrimitive?.contentOrNull.orEmpty()
        val accountKey = props?.get("accountKey")?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { fallbackAccountKey }

        return CloudBackupGenerationSummary(
            fileId = id,
            fileName = name,
            exportedAtMillis = exportedAt,
            modifiedAtMillis = modifiedMillis,
            sizeBytes = sizeBytes,
            encryptionMode = CloudBackupEncryptionMode.fromId(modeRaw),
            schemaVersion = schemaVersion,
            sha256Hex = sha256,
            md5Checksum = md5,
            habitCount = habits,
            journalCount = journals,
            voiceAttachmentCount = voice,
            deviceLabel = device,
            accountKey = accountKey,
            contentDigest = contentDigest
        )
    }

    private fun readBoundedText(stream: java.io.InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        val bytes = readBoundedBytes(stream, maxBytes.toLong()) ?: return ""
        return String(bytes, Charsets.UTF_8)
    }

    private fun readBoundedBytes(stream: java.io.InputStream, maxBytes: Long): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        stream.use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }

    private fun mapHttpError(code: Int, body: String): RemoteCloudError {
        val lower = body.lowercase()
        return when {
            code == 401 -> RemoteCloudError.Unauthorized()
            code == 403 && lower.contains("ratelimit") ->
                RemoteCloudError.NetworkOrTransient("Google Drive rate limit reached temporarily. Will retry.")
            code == 403 && (lower.contains("storagequotaexceeded") || lower.contains("quota")) ->
                RemoteCloudError.QuotaExceeded()
            code == 403 && (lower.contains("insufficient") || lower.contains("permission") || lower.contains("scope")) ->
                RemoteCloudError.InsufficientDriveConsent()
            code == 403 -> RemoteCloudError.InsufficientDriveConsent()
            code == 404 -> RemoteCloudError.NotFound()
            code == 429 || code in 500..599 ->
                RemoteCloudError.NetworkOrTransient("Google Drive temporarily unavailable (HTTP $code). Will retry.")
            else -> RemoteCloudError.Rejected("Google Drive rejected the request (HTTP $code).")
        }
    }

    private fun mapNetworkThrowable(t: Throwable): RemoteCloudError = when (t) {
        is UnknownHostException, is SocketTimeoutException, is IOException ->
            RemoteCloudError.NetworkOrTransient("Network unavailable while contacting Google Drive.")
        else -> RemoteCloudError.NetworkOrTransient("Cloud sync failed due to a temporary error.")
    }
}

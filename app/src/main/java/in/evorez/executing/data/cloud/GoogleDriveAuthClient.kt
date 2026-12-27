package `in`.evorez.executing.data.cloud

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome()
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome()
    data object Cancelled : DriveAuthOutcome()
    data class Failed(val message: String, val isRetryable: Boolean = true) : DriveAuthOutcome()
}

interface DriveAuthorizationClient {
    suspend fun authorizeDriveAppData(
        context: Context,
        email: String,
        accountKey: String,
        forceRefresh: Boolean = false
    ): DriveAuthOutcome

    fun parseConsentActivityResult(context: Context, accountKey: String, data: Intent?): DriveAuthOutcome

    fun invalidateToken(accountKey: String)

    suspend fun disconnectAndRevoke(context: Context, accountKey: String, email: String)
}

/**
 * Keeps OAuth access tokens strictly in volatile process memory (never written to DataStore,
 * Room, files, or logs) and scoped by [accountKey].
 */
object DriveSessionTokenStore {
    private data class CachedToken(val token: String, val cachedAtMs: Long)
    private val tokens = ConcurrentHashMap<String, CachedToken>()
    private const val SOFT_TTL_MS = 45L * 60L * 1000L

    fun get(accountKey: String, nowMs: Long = System.currentTimeMillis()): String? {
        if (accountKey.isBlank()) return null
        val entry = tokens[accountKey] ?: return null
        if (nowMs - entry.cachedAtMs > SOFT_TTL_MS) {
            tokens.remove(accountKey)
            return null
        }
        return entry.token
    }

    fun put(accountKey: String, accessToken: String, nowMs: Long = System.currentTimeMillis()) {
        if (accountKey.isBlank() || accessToken.isBlank()) return
        tokens[accountKey] = CachedToken(accessToken, nowMs)
    }

    fun remove(accountKey: String): String? = tokens.remove(accountKey)?.token

    fun clearAll() {
        tokens.clear()
    }
}

class AndroidDriveAuthorizationClient(
    private val playServicesChecker: PlayServicesAvailabilityChecker = AndroidPlayServicesAvailabilityChecker
) : DriveAuthorizationClient {

    override suspend fun authorizeDriveAppData(
        context: Context,
        email: String,
        accountKey: String,
        forceRefresh: Boolean
    ): DriveAuthOutcome {
        if (email.isBlank() || accountKey.isBlank()) {
            return DriveAuthOutcome.Failed("Sign in with Google before authorizing Drive backup.", isRetryable = false)
        }
        when (playServicesChecker.check(context)) {
            PlayServicesStatus.UNAVAILABLE ->
                return DriveAuthOutcome.Failed("Google Play Services is unavailable or disabled on this device.", isRetryable = true)
            PlayServicesStatus.UPDATE_REQUIRED ->
                return DriveAuthOutcome.Failed("Please update Google Play Services to connect Google Drive backup.", isRetryable = true)
            PlayServicesStatus.AVAILABLE -> Unit
        }
        if (forceRefresh) {
            val stale = DriveSessionTokenStore.remove(accountKey)
            if (!stale.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    runCatching { GoogleAuthUtil.clearToken(context.applicationContext, stale) }
                }
            }
        } else {
            DriveSessionTokenStore.get(accountKey)?.let { cached ->
                return DriveAuthOutcome.Authorized(cached)
            }
        }

        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GoogleAuthConfig.DRIVE_APPDATA_SCOPE)))
            .setAccount(Account(email, "com.google"))
            .build()

        val clientContext = context.findActivityOrNull() ?: context
        return try {
            val result = Identity.getAuthorizationClient(clientContext)
                .authorize(request)
                .awaitResult()
            mapAuthorizationResult(accountKey, result)
        } catch (e: ApiException) {
            when (e.statusCode) {
                CommonStatusCodes.CANCELED -> DriveAuthOutcome.Cancelled
                CommonStatusCodes.NETWORK_ERROR ->
                    DriveAuthOutcome.Failed("Network unavailable while verifying Google Drive access.", isRetryable = true)
                CommonStatusCodes.TIMEOUT ->
                    DriveAuthOutcome.Failed("Google Drive request timed out. Please check your connection and try again.", isRetryable = true)
                CommonStatusCodes.SIGN_IN_REQUIRED ->
                    DriveAuthOutcome.Failed("Please sign in with Google again to reconnect Drive.", isRetryable = true)
                CommonStatusCodes.SERVICE_VERSION_UPDATE_REQUIRED,
                CommonStatusCodes.SERVICE_DISABLED,
                CommonStatusCodes.API_NOT_CONNECTED ->
                    DriveAuthOutcome.Failed("Please install or update Google Play Services to connect Google Drive.", isRetryable = true)
                else ->
                    DriveAuthOutcome.Failed("Unable to authorize Google Drive app storage.", isRetryable = true)
            }
        } catch (_: CancellationException) {
            DriveAuthOutcome.Cancelled
        } catch (_: Throwable) {
            DriveAuthOutcome.Failed("Google Drive authorization failed. Please try again.", isRetryable = true)
        }
    }

    override fun parseConsentActivityResult(
        context: Context,
        accountKey: String,
        data: Intent?
    ): DriveAuthOutcome {
        if (data == null) return DriveAuthOutcome.Cancelled
        return try {
            val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            mapAuthorizationResult(accountKey, result)
        } catch (e: ApiException) {
            if (e.statusCode == CommonStatusCodes.CANCELED) {
                DriveAuthOutcome.Cancelled
            } else {
                DriveAuthOutcome.Failed("Google Drive permission was not granted.", isRetryable = true)
            }
        } catch (_: Throwable) {
            DriveAuthOutcome.Failed("Google Drive permission was cancelled or failed.", isRetryable = true)
        }
    }

    override fun invalidateToken(accountKey: String) {
        DriveSessionTokenStore.remove(accountKey)
    }

    override suspend fun disconnectAndRevoke(context: Context, accountKey: String, email: String) {
        val token = DriveSessionTokenStore.remove(accountKey)
        withContext(Dispatchers.IO) {
            if (!token.isNullOrBlank()) {
                runCatching { GoogleAuthUtil.clearToken(context.applicationContext, token) }
                runCatching {
                    val encoded = java.net.URLEncoder.encode(token, Charsets.UTF_8.name())
                    val body = "token=$encoded".toByteArray(Charsets.UTF_8)
                    val conn = (URL("https://oauth2.googleapis.com/revoke").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 8_000
                        readTimeout = 8_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                        setFixedLengthStreamingMode(body.size)
                    }
                    try {
                        conn.outputStream.use { it.write(body) }
                        conn.responseCode
                    } finally {
                        conn.disconnect()
                    }
                }
            }
        }
    }

    private fun mapAuthorizationResult(
        accountKey: String,
        result: AuthorizationResult
    ): DriveAuthOutcome {
        if (result.hasResolution()) {
            val pi = result.pendingIntent
            return if (pi != null) {
                DriveAuthOutcome.NeedsConsent(pi)
            } else {
                DriveAuthOutcome.Failed("Google Drive consent prompt could not be opened.")
            }
        }
        val token = result.accessToken.orEmpty()
        return if (token.isNotBlank()) {
            DriveSessionTokenStore.put(accountKey, token)
            DriveAuthOutcome.Authorized(token)
        } else {
            DriveAuthOutcome.Failed("Google Drive did not return an authorization token.")
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            when {
                task.isCanceled -> cont.cancel(CancellationException("Task was cancelled"))
                task.exception != null -> cont.resumeWithException(task.exception!!)
                else -> cont.resume(task.result)
            }
        }
    }
}

package `in`.evorez.executing.platform.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.SystemClock
import android.view.Window
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import `in`.evorez.executing.data.preferences.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

enum class DeviceCredentialStatus {
    AVAILABLE,
    BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE,
    CREDENTIAL_REMOVED,
    UNKNOWN
}

enum class AppLockAuthErrorKind {
    CANCELLED,
    LOCKOUT,
    TEMPORARY_OR_HARDWARE,
    CREDENTIAL_REMOVED
}

sealed interface AppLockToggleDecision {
    data class RequireAuthentication(
        val targetEnabled: Boolean,
        val title: String,
        val subtitle: String
    ) : AppLockToggleDecision

    data class ApplyDirectly(val targetEnabled: Boolean) : AppLockToggleDecision

    data class Rejected(val message: String) : AppLockToggleDecision
}

private data class OneTimeAlarmGrant(
    val habitId: Long,
    val dateIso: String,
    val issuedAtElapsedMs: Long,
    val expiresAtElapsedMs: Long
)

/**
 * Single source of truth for App Lock runtime state, toggle policy, and BiometricPrompt authentication.
 *
 * NOTE: Protects UI access to EXECUTING on launch and relaunch; it does not encrypt
 * the underlying SQLite file (transparently disclosed in Privacy & Security settings).
 */
object AppLockManager {

    internal const val SUPPRESS_RELOCK_TIMEOUT_NS: Long = 10_000_000_000L
    internal const val ALARM_GRANT_TTL_MS: Long = 15_000L

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    @Volatile
    var isAuthenticating: Boolean = false
        private set

    @Volatile
    private var suppressNextBackgroundLock: Boolean = false

    @Volatile
    private var suppressRelockSetAtNs: Long = 0L

    private val externalAuthFlowDepth = AtomicInteger(0)

    private val oneTimeAlarmGrants = ConcurrentHashMap<String, OneTimeAlarmGrant>()

    private val authenticators: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }

    fun unlock() {
        _isUnlocked.value = true
    }

    fun lock() {
        _isUnlocked.value = false
    }

    /**
     * Suppresses re-locking for the next external system activity (e.g., SAF file picker or
     * Android App Settings) launched deliberately from inside the app.
     */
    fun suppressNextRelockForSystemActivity() {
        suppressNextRelockForSystemActivityAt(System.nanoTime())
    }

    internal fun suppressNextRelockForSystemActivityAt(nowNs: Long) {
        suppressRelockSetAtNs = nowNs
        suppressNextBackgroundLock = true
    }

    fun beginExternalAuthFlow() {
        externalAuthFlowDepth.incrementAndGet()
        suppressNextRelockForSystemActivity()
    }

    fun endExternalAuthFlow() {
        val remaining = externalAuthFlowDepth.updateAndGet { cur -> (cur - 1).coerceAtLeast(0) }
        if (remaining == 0) {
            clearSuppressRelock()
        }
    }

    fun clearSuppressRelock() {
        if (externalAuthFlowDepth.get() > 0) return
        suppressNextBackgroundLock = false
        suppressRelockSetAtNs = 0L
    }

    /**
     * If a transient system dialog/chooser returned window focus to the activity without stopping it,
     * clear any unused background-relock suppression so a subsequent genuine Home-press locks normally.
     * While an external Google auth / Drive consent flow is actively running, keep suppression intact
     * across transient Credential Manager / Play Services window focus transitions.
     */
    fun onActivityWindowFocusGained() {
        if (!isAuthenticating && externalAuthFlowDepth.get() == 0 && suppressNextBackgroundLock) {
            clearSuppressRelock()
        }
    }

    fun onActivityStopped(isChangingConfigurations: Boolean, appLockEnabled: Boolean) {
        onActivityStoppedAt(
            isChangingConfigurations = isChangingConfigurations,
            appLockEnabled = appLockEnabled,
            nowNs = System.nanoTime()
        )
    }

    internal fun onActivityStoppedAt(
        isChangingConfigurations: Boolean,
        appLockEnabled: Boolean,
        nowNs: Long
    ) {
        if (isChangingConfigurations || isAuthenticating) return
        if (suppressNextBackgroundLock) {
            val ageNs = nowNs - suppressRelockSetAtNs
            suppressNextBackgroundLock = false
            suppressRelockSetAtNs = 0L
            if (ageNs in 0L..SUPPRESS_RELOCK_TIMEOUT_NS) {
                return
            }
        }
        if (appLockEnabled) {
            _isUnlocked.value = false
        }
    }

    fun applySecureWindowFlag(window: Window, enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    /**
     * Issues a single-use, short-lived in-process authorization token after successful user
     * authentication (or when App Lock is off) so [AlarmRingingService] can complete an alarm
     * even after [AlarmActivity] finishes and re-locks the UI. Never trusts external intent extras.
     * Uses monotonic [SystemClock.elapsedRealtime] so wall-clock jumps cannot extend or spoof grants.
     */
    fun issueOneTimeAlarmGrant(
        habitId: Long,
        dateIso: String,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): String {
        pruneExpiredAlarmGrants(nowElapsedMs)
        val token = UUID.randomUUID().toString()
        oneTimeAlarmGrants[token] = OneTimeAlarmGrant(
            habitId = habitId,
            dateIso = dateIso,
            issuedAtElapsedMs = nowElapsedMs,
            expiresAtElapsedMs = nowElapsedMs + ALARM_GRANT_TTL_MS
        )
        return token
    }

    fun consumeOneTimeAlarmGrant(
        token: String?,
        habitId: Long,
        dateIso: String,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): Boolean {
        pruneExpiredAlarmGrants(nowElapsedMs)
        val clean = token?.takeIf { it.isNotBlank() } ?: return false
        val grant = oneTimeAlarmGrants.remove(clean) ?: return false
        return grant.habitId == habitId &&
            grant.dateIso == dateIso &&
            nowElapsedMs >= grant.issuedAtElapsedMs &&
            nowElapsedMs <= grant.expiresAtElapsedMs
    }

    fun clearOneTimeAlarmGrants() {
        oneTimeAlarmGrants.clear()
    }

    private fun pruneExpiredAlarmGrants(nowElapsedMs: Long) {
        val it = oneTimeAlarmGrants.entries.iterator()
        while (it.hasNext()) {
            if (nowElapsedMs > it.next().value.expiresAtElapsedMs) {
                it.remove()
            }
        }
    }

    fun evaluateToggle(
        desiredEnabled: Boolean,
        deviceAuthAvailable: Boolean,
        hasActivity: Boolean
    ): AppLockToggleDecision {
        return if (desiredEnabled) {
            when {
                !deviceAuthAvailable -> AppLockToggleDecision.Rejected(
                    "Set up a screen lock (PIN, pattern, or biometric) in Android Settings first."
                )
                !hasActivity -> AppLockToggleDecision.Rejected(
                    "Unable to launch authentication prompt from this context."
                )
                else -> AppLockToggleDecision.RequireAuthentication(
                    targetEnabled = true,
                    title = "Enable App Lock",
                    subtitle = "Verify your identity to lock EXECUTING on launch"
                )
            }
        } else {
            when {
                // Only bypass auth on disable when device screen lock itself was genuinely removed.
                !deviceAuthAvailable -> AppLockToggleDecision.ApplyDirectly(targetEnabled = false)
                !hasActivity -> AppLockToggleDecision.Rejected(
                    "Unable to launch authentication prompt from this context."
                )
                else -> AppLockToggleDecision.RequireAuthentication(
                    targetEnabled = false,
                    title = "Disable App Lock",
                    subtitle = "Verify your identity to turn off App Lock"
                )
            }
        }
    }

    /**
     * Shared App Lock toggle coordinator used across all six editions.
     */
    fun requestAppLockToggle(
        context: Context,
        activity: FragmentActivity?,
        desiredEnabled: Boolean,
        onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
        onStatusMessage: (String?) -> Unit
    ) {
        val status = checkDeviceCredentialStatus(context)
        val authAvailable = status == DeviceCredentialStatus.AVAILABLE ||
            status == DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE ||
            status == DeviceCredentialStatus.UNKNOWN
        val decision = evaluateToggle(
            desiredEnabled = desiredEnabled,
            deviceAuthAvailable = if (desiredEnabled) {
                status == DeviceCredentialStatus.AVAILABLE ||
                    status == DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE
            } else {
                authAvailable
            },
            hasActivity = activity != null
        )
        when (decision) {
            is AppLockToggleDecision.Rejected -> onStatusMessage(decision.message)
            is AppLockToggleDecision.ApplyDirectly -> {
                onStatusMessage(null)
                onUpdateSettings { it.copy(appLockEnabled = decision.targetEnabled) }
                if (!decision.targetEnabled) {
                    unlock()
                }
            }
            is AppLockToggleDecision.RequireAuthentication -> {
                val targetActivity = activity ?: run {
                    onStatusMessage("Unable to launch authentication prompt from this context.")
                    return
                }
                authenticate(
                    activity = targetActivity,
                    title = decision.title,
                    subtitle = decision.subtitle,
                    onSuccess = {
                        onStatusMessage(null)
                        onUpdateSettings { it.copy(appLockEnabled = decision.targetEnabled) }
                    },
                    onError = { msg ->
                        onStatusMessage(msg)
                    }
                )
            }
        }
    }

    fun checkDeviceCredentialStatus(context: Context): DeviceCredentialStatus {
        val mgr = BiometricManager.from(context)
        val canAuth = runCatching { mgr.canAuthenticate(authenticators) }
            .getOrDefault(BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED)
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val keyguardSecure = km?.isDeviceSecure

        return classifyCredentialSignals(
            biometricCanAuth = canAuth,
            keyguardIsDeviceSecure = keyguardSecure
        )
    }

    internal fun classifyCredentialSignals(
        biometricCanAuth: Int,
        keyguardIsDeviceSecure: Boolean?
    ): DeviceCredentialStatus {
        return when {
            biometricCanAuth == BiometricManager.BIOMETRIC_SUCCESS -> DeviceCredentialStatus.AVAILABLE
            keyguardIsDeviceSecure == true -> DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE
            keyguardIsDeviceSecure == false -> DeviceCredentialStatus.CREDENTIAL_REMOVED
            else -> DeviceCredentialStatus.UNKNOWN
        }
    }

    fun isDeviceAuthAvailable(context: Context): Boolean {
        return when (checkDeviceCredentialStatus(context)) {
            DeviceCredentialStatus.AVAILABLE,
            DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE -> true
            DeviceCredentialStatus.CREDENTIAL_REMOVED,
            DeviceCredentialStatus.UNKNOWN -> false
        }
    }

    internal fun classifyBiometricError(
        errorCode: Int,
        credentialStatus: DeviceCredentialStatus
    ): AppLockAuthErrorKind {
        return when (errorCode) {
            BiometricPrompt.ERROR_CANCELED,
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_NEGATIVE_BUTTON -> AppLockAuthErrorKind.CANCELLED

            BiometricPrompt.ERROR_LOCKOUT,
            BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> AppLockAuthErrorKind.LOCKOUT

            BiometricPrompt.ERROR_NO_BIOMETRICS,
            BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> {
                if (credentialStatus == DeviceCredentialStatus.CREDENTIAL_REMOVED) {
                    AppLockAuthErrorKind.CREDENTIAL_REMOVED
                } else {
                    AppLockAuthErrorKind.TEMPORARY_OR_HARDWARE
                }
            }

            else -> AppLockAuthErrorKind.TEMPORARY_OR_HARDWARE
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock EXECUTING",
        subtitle: String = "Verify your identity to access your personal workspace",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onErrorDetailed: ((AppLockAuthErrorKind, String) -> Unit)? = null
    ) {
        val status = checkDeviceCredentialStatus(activity)
        if (status == DeviceCredentialStatus.CREDENTIAL_REMOVED) {
            val msg = "No biometric or device PIN/pattern lock is configured on this device."
            onError(msg)
            onErrorDetailed?.invoke(AppLockAuthErrorKind.CREDENTIAL_REMOVED, msg)
            return
        }
        if (isAuthenticating) return
        isAuthenticating = true

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    isAuthenticating = false
                    _isUnlocked.value = true
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    isAuthenticating = false
                    val currentStatus = checkDeviceCredentialStatus(activity)
                    val kind = classifyBiometricError(errorCode, currentStatus)
                    val msg = when (kind) {
                        AppLockAuthErrorKind.CANCELLED ->
                            "Authentication cancelled. App Lock remains enabled — tap Unlock to retry."
                        AppLockAuthErrorKind.LOCKOUT ->
                            "Too many failed attempts. Wait or use your device PIN, pattern, or password to unlock."
                        AppLockAuthErrorKind.TEMPORARY_OR_HARDWARE ->
                            errString.toString().ifBlank {
                                "Biometric authentication is temporarily unavailable. Use your device screen lock or retry."
                            }
                        AppLockAuthErrorKind.CREDENTIAL_REMOVED ->
                            "Screen lock was removed from Android Settings. Re-enable a screen lock or disable App Lock to recover access."
                    }
                    onError(msg)
                    onErrorDetailed?.invoke(kind, msg)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // BiometricPrompt handles retries natively; keep authenticating = true until resolved/error.
                }
            }
        )

        val info = buildPromptInfo(title, subtitle, status)
        runCatching {
            prompt.authenticate(info)
        }.onFailure { err ->
            isAuthenticating = false
            val msg = err.localizedMessage ?: "Unable to start authentication prompt. App Lock remains enabled."
            onError(msg)
            onErrorDetailed?.invoke(AppLockAuthErrorKind.TEMPORARY_OR_HARDWARE, msg)
        }
    }

    @Suppress("DEPRECATION")
    private fun buildPromptInfo(
        title: String,
        subtitle: String,
        status: DeviceCredentialStatus
    ): BiometricPrompt.PromptInfo {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R &&
            status == DeviceCredentialStatus.BIOMETRIC_UNAVAILABLE_CREDENTIAL_AVAILABLE
        ) {
            return BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDeviceCredentialAllowed(true)
                .build()
        }
        return try {
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(authenticators)
                .build()
        } catch (_: IllegalArgumentException) {
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDeviceCredentialAllowed(true)
                .build()
        }
    }
}

tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

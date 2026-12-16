package `in`.evorez.executing.platform.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for App Lock runtime state and BiometricPrompt authentication.
 *
 * NOTE: Protects UI access to EXECUTING on launch and relaunch; it does not encrypt
 * the underlying SQLite file (transparently disclosed in Privacy & Security settings).
 */
object AppLockManager {

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    @Volatile
    var isAuthenticating: Boolean = false
        private set

    @Volatile
    private var suppressNextBackgroundLock: Boolean = false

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
        suppressNextBackgroundLock = true
    }

    fun clearSuppressRelock() {
        suppressNextBackgroundLock = false
    }

    fun onActivityStopped(isChangingConfigurations: Boolean, appLockEnabled: Boolean) {
        if (isChangingConfigurations || isAuthenticating) return
        if (suppressNextBackgroundLock) {
            suppressNextBackgroundLock = false
            return
        }
        if (appLockEnabled) {
            _isUnlocked.value = false
        }
    }

    fun isDeviceAuthAvailable(context: Context): Boolean {
        val mgr = BiometricManager.from(context)
        val canAuth = mgr.canAuthenticate(authenticators)
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) return true
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock EXECUTING",
        subtitle: String = "Verify your identity to access your personal workspace",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isDeviceAuthAvailable(activity)) {
            onError("No biometric or device PIN/pattern lock is configured on this device.")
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
                    onError(errString.toString().ifBlank { "Authentication cancelled." })
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // BiometricPrompt handles retries natively; keep authenticating = true until resolved/error.
                }
            }
        )

        val info = buildPromptInfo(title, subtitle)
        runCatching {
            prompt.authenticate(info)
        }.onFailure { err ->
            isAuthenticating = false
            onError(err.localizedMessage ?: "Unable to start biometric prompt.")
        }
    }

    @Suppress("DEPRECATION")
    private fun buildPromptInfo(title: String, subtitle: String): BiometricPrompt.PromptInfo {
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

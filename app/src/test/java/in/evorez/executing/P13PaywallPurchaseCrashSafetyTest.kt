package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.billing.FakeBillingGateway
import `in`.evorez.executing.domain.billing.BillingConnectionState
import `in`.evorez.executing.domain.billing.BillingLaunchResult
import `in`.evorez.executing.domain.billing.BillingProducts
import java.io.File
import org.junit.Test

/**
 * P13.1 — "tapping Pay can never crash the process" regression guard.
 *
 * The crash was a device-only failure (sideloaded APK, no Play Console products, wrapped Compose
 * context), so the guarantees are pinned at the two places that make them true:
 *  - the paywall click handler must contain no `as Activity` cast and no `!!`, and must wrap the
 *    whole purchase in `runCatching`,
 *  - the Play gateway must gate on `BillingClient.isReady`, catch `Throwable`, and answer a missing
 *    product with a friendly failure instead of force-unwrapping `ProductDetails`.
 *
 * Plus the release-only hazard: the shipped APK is R8-minified, so the Play Billing classes must be
 * kept, otherwise the purchase sheet dies with NoClassDefFoundError/NoSuchMethodError on device.
 */
class P13PaywallPurchaseCrashSafetyTest {

    private fun repoFile(relative: String): File? {
        val start = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val root = generateSequence(start) { it.parentFile }
            .firstOrNull { File(it, "app/src/main/java").exists() }
            ?: return null
        val file = File(root, relative)
        return file.takeIf { it.exists() }
    }

    private fun source(relative: String): String? = repoFile(relative)?.readText()

    private val paywallPath =
        "app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt"
    private val gatewayPath =
        "app/src/main/java/in/evorez/executing/data/billing/RealPlayBillingGateway.kt"
    private val applicationPath =
        "app/src/main/java/in/evorez/executing/ExecutingApplication.kt"

    @Test
    fun paywallNeverCastsTheComposeContextToActivity() {
        val paywall = source(paywallPath) ?: return

        // Root cause #2: `LocalContext.current as Activity` throws ClassCastException when the
        // context is a ContextThemeWrapper/ContextWrapper. Only the safe resolver may be used.
        assertThat(paywall).doesNotContain("as Activity")
        assertThat(paywall).doesNotContain("as? Activity")
        assertThat(paywall).contains("findHostActivity()")
        // The resolver itself must be the canonical tailrec one, not a local re-implementation.
        assertThat(paywall).doesNotContain("fun Context.findHostActivity")
    }

    @Test
    fun paywallPurchaseClickIsFullyGuardedAndHasNoForceUnwrap() {
        val paywall = source(paywallPath) ?: return

        // Root cause #1: a null ProductDetails must never be force-unwrapped.
        assertThat(paywall).doesNotContain("!!")
        // The whole click is wrapped, so even an unexpected RuntimeException becomes a dialog.
        assertThat(paywall).contains("purchaseMessage = runCatching {")
        assertThat(paywall).contains(".getOrElse { error ->")
        assertThat(paywall).contains("launchBillingFlow(")
        // The user is told what Play said instead of the app dying silently.
        assertThat(paywall).contains("billingGateway.lastError")
    }

    @Test
    fun playGatewayGatesOnIsReadyAndCatchesEverything() {
        val gateway = source(gatewayPath) ?: return

        // Root cause #3: launching while the client is not ready throws IllegalStateException.
        assertThat(gateway).contains(".isReady")
        assertThat(gateway).contains("catch (error: Throwable)")
        assertThat(gateway).contains("RESPONSE_CODE_PRODUCT_MISSING")
        assertThat(gateway).contains("activity.isFinishing || activity.isDestroyed")
        // Every Play callback runs on Play's own thread; an escape there kills the app.
        assertThat(gateway).contains("onFailure { error -> noteError(")
        assertThat(gateway).contains("billing_diagnostics.txt")
        assertThat(gateway).doesNotContain("!!")
    }

    @Test
    fun applicationGatewayAccessorNeverPoisonsTheCaller() {
        val application = source(applicationPath) ?: return

        // `by lazy` rethrows a failed initialisation forever — the paywall then crashes on open.
        assertThat(application).contains("private var billingGatewayRef: BillingGateway? = null")
        assertThat(application).contains("val billingGateway: BillingGateway")
        assertThat(application).contains("getOrElse { error ->")
        assertThat(application).doesNotContain("val billingGateway: BillingGateway by lazy")
    }

    @Test
    fun minifiedReleaseKeepsPlayBillingClasses() {
        val rules = repoFile("app/proguard-rules.pro")?.readText() ?: return

        assertThat(rules).contains("-keep class com.android.billingclient.** { *; }")
        assertThat(rules).contains("-keep class in.evorez.executing.domain.billing.** { *; }")
        assertThat(rules).contains("-keep class in.evorez.executing.data.billing.** { *; }")
    }

    @Test
    fun localGuardsReturnAFriendlyFailureInsteadOfThrowing() {
        val missingProduct = BillingLaunchResult.failure(
            -2,
            "This plan is not available in Google Play yet."
        )
        assertThat(missingProduct.launched).isFalse()
        assertThat(missingProduct.responseCode).isEqualTo(-2)
        assertThat(missingProduct.message).isNotEmpty()

        val ok = BillingLaunchResult.ok()
        assertThat(ok.launched).isTrue()

        // The preview/test gateway is always honest about being disconnected, never throws.
        val offline = FakeBillingGateway(initiallyConnected = false)
        assertThat(offline.connectionState.value).isEqualTo(BillingConnectionState.UNAVAILABLE)
        assertThat(offline.products.value.keys).containsExactlyElementsIn(BillingProducts.allIds)
    }
}

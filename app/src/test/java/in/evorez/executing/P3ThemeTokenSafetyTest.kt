package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/**
 * P3 Part 2 — theme-token safety.
 *
 * A cheap static guard against the exact regression the redesign must not introduce: a screen that
 * hardcodes light-only colours (white / black / sky-blue / brand crimson) and therefore breaks
 * Dark / AMOLED and the special editions (Vertex, Neon, Lumina, Mochi, Aura).
 *
 * The scope is deliberately narrow and honest: it covers the screens that were rebuilt on theme
 * tokens in P3 Part 2, so the guard stays green and meaningful. New redesigns should be added here.
 */
class P3ThemeTokenSafetyTest {

    private fun source(path: String): String {
        val candidates = listOf(
            File(path),
            File("../$path"),
            File(System.getProperty("user.dir"), path),
            File(System.getProperty("user.dir"), "../$path")
        )
        val file = candidates.firstOrNull { it.exists() }
        checkNotNull(file) { "Source file not found: $path (cwd=${System.getProperty("user.dir")})" }
        return file.readText()
    }

    /** Extracts one top-level `private fun …` block by brace counting. */
    private fun functionBody(source: String, header: String): String {
        val start = source.indexOf(header)
        check(start >= 0) { "Function header not found: $header" }
        var depth = 0
        var i = source.indexOf('{', start)
        val from = i
        while (i < source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(from, i + 1)
                }
            }
            i++
        }
        error("Unbalanced braces for $header")
    }

    @Test
    fun welcomePageIsBuiltOnThemeTokensOnly() {
        val source = source("app/src/main/java/in/evorez/executing/ui/screens/onboarding/OnboardingScreen.kt")
        val body = functionBody(source, "private fun OnboardingPage1Beginning(")

        // No hardcoded light-only colours in the rebuilt welcome page.
        assertThat(body).doesNotContain("Color(0xFF")
        assertThat(body).doesNotContain("CrimsonPrimary")
        assertThat(body).doesNotContain("CrimsonGlow")
        assertThat(body).doesNotContain("CrimsonDeep")
        assertThat(body).doesNotContain("ObsidianSurface")

        // It reads semantics from the live theme instead.
        assertThat(body).contains("ExecutingTheme.colors")
        assertThat(body).contains("colors.accent")
        assertThat(body).contains("colors.textPrimary")
        assertThat(body).contains("colors.textSecondary")
        assertThat(body).contains("colors.surface")
    }

    @Test
    fun welcomePagePublishesOnlyHonestValuePillars() {
        val source = source("app/src/main/java/in/evorez/executing/ui/screens/onboarding/OnboardingScreen.kt")
        val body = functionBody(source, "private fun OnboardingPage1Beginning(")

        // No fabricated social proof anywhere on the welcome page.
        listOf("567", "Happy Users", "★★★★★", "reviews", "subscribers", "Loved by").forEach { fake ->
            assertThat(body).doesNotContain(fake)
        }
        assertThat(body).contains("Distraction-free focus")
        assertThat(body).contains("Encrypted, local-first")
        assertThat(body).contains("Built for daily execution")
    }

    @Test
    fun paywallKeepsASingleContinueFreeEscapeAndNoFakeCheckout() {
        val source = source("app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt")

        // Exactly one visible "Continue Free" button (the header escape), not a duplicate CTA pair.
        // The label is a resource now, so count the resource reference.
        val visibleCta = Regex("""R\.string\.ui_continue_free""")
        assertThat(visibleCta.findAll(source).count()).isEqualTo(1)

        // No fabricated trial / no-payment checkout promises.
        listOf("No payment now", "free week", "Start your FREE", "567,349").forEach { fake ->
            assertThat(source).doesNotContain(fake)
        }
        // P13: Restore Purchases is wired to the real Play Billing gateway (which feeds the
        // entitlement manager through BillingEntitlementBridge) instead of a fake local helper.
        assertThat(source).contains("billingGateway.restorePurchases {")
        assertThat(source).contains("launchBillingFlow(")
        assertThat(source).contains("BillingProducts.productIdFor(")
        assertThat(source).contains("BillingProducts.fallbackPriceFor(")
    }
}

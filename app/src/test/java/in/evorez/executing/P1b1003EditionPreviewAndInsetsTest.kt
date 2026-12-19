package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.SafeAreaInsets
import `in`.evorez.executing.ui.components.premium.EditionPreviewCatalog
import androidx.compose.ui.unit.dp
import org.junit.Test
import java.io.File

class P1b1003EditionPreviewAndInsetsTest {

    @Test
    fun `edition preview catalog covers all six editions with isolated sample data`() {
        val editions = EditionPreviewCatalog.orderedEditions
        assertThat(editions).containsExactly(
            AppEdition.CLASSIC,
            AppEdition.VERTEX,
            AppEdition.NEON,
            AppEdition.LUMINA,
            AppEdition.MOCHI,
            AppEdition.AURA
        ).inOrder()

        editions.forEach { edition ->
            val data = EditionPreviewCatalog.sampleData(edition)
            assertThat(data.edition).isEqualTo(edition)
            assertThat(data.executionScore).isEqualTo(84)
            assertThat(data.streakDays).isEqualTo(14)
            assertThat(data.completedCount).isEqualTo(4)
            assertThat(data.totalCount).isEqualTo(6)
            assertThat(data.completionPercent).isEqualTo(66)
            assertThat(data.habits).hasSize(6)
            assertThat(EditionPreviewCatalog.titleFor(edition)).isNotEmpty()
            assertThat(EditionPreviewCatalog.tagFor(edition)).isNotEmpty()
            assertThat(EditionPreviewCatalog.highlightsFor(edition)).isNotEmpty()
            assertThat(EditionPreviewCatalog.supportsLightDarkToggle(edition)).isTrue()
        }
    }

    @Test
    fun `temporary habit toggle updates sample metrics without mutating baseline`() {
        val base = EditionPreviewCatalog.sampleData(AppEdition.VERTEX)
        val toggled = EditionPreviewCatalog.sampleData(
            edition = AppEdition.VERTEX,
            toggledHabitIds = setOf("preview_hydration")
        )
        assertThat(toggled.completedCount).isEqualTo(5)
        assertThat(toggled.executionScore).isEqualTo(88)
        assertThat(toggled.habits.first { it.id == "preview_hydration" }.completed).isTrue()

        // Fresh call remains untouched at baseline
        val fresh = EditionPreviewCatalog.sampleData(AppEdition.VERTEX)
        assertThat(fresh.completedCount).isEqualTo(base.completedCount)
        assertThat(fresh.executionScore).isEqualTo(base.executionScore)
    }

    @Test
    fun `safe area insets resolves effective bottom with ime`() {
        val closedIme = SafeAreaInsets(top = 36.dp, bottom = 24.dp, imeBottom = 0.dp)
        assertThat(closedIme.effectiveBottomWithIme).isEqualTo(24.dp)

        val openIme = SafeAreaInsets(top = 36.dp, bottom = 24.dp, imeBottom = 290.dp)
        assertThat(openIme.effectiveBottomWithIme).isEqualTo(290.dp)
    }

    @Test
    fun `source invariants enforce nested inset safety, system bar contrast, and preview isolation`() {
        val root = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "app/src/main/java").exists() }
            ?: return

        val shell = File(root, "app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShell.kt").readText()
        assertThat(shell).contains("imeBottom = imeBottomPadding")
        assertThat(shell).contains("WindowInsets.navigationBars.union(WindowInsets.displayCutout)")

        val nestedScreensUsingSafeInsets = listOf(
            "app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/rewards/StreakDetailsScreen.kt",
            "app/src/main/java/in/evorez/executing/widget/HomescreenWidgetsSettingsScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/journal/JournalScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/components/widgets/UniversalWidgetSession.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/onboarding/OnboardingScreen.kt"
        )
        nestedScreensUsingSafeInsets.forEach { rel ->
            val src = File(root, rel).readText()
            assertThat(src).doesNotContain(".statusBarsPadding(")
            assertThat(src).doesNotContain(".navigationBarsPadding(")
        }

        val premiumScreen = File(root, "app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt").readText()
        assertThat(premiumScreen).contains("ExecutingSystemBarsEffect(")
        assertThat(premiumScreen).contains("EditionPreviewCarousel(")
        assertThat(premiumScreen).contains("FullScreenEditionPreview(")

        val onboardingScreen = File(root, "app/src/main/java/in/evorez/executing/ui/screens/onboarding/OnboardingScreen.kt").readText()
        assertThat(onboardingScreen).contains("ExecutingSystemBarsEffect(")
        assertThat(onboardingScreen).contains("EditionCompactThumbnail(")

        val previewModels = File(root, "app/src/main/java/in/evorez/executing/ui/components/premium/EditionPreviewModels.kt").readText()
        val previewUi = File(root, "app/src/main/java/in/evorez/executing/ui/components/premium/EditionHomePreview.kt").readText()
        assertThat(previewUi).contains("decorFitsSystemWindows = false")
        assertThat(previewUi).contains("ExecutingSystemBarsEffect(")

        listOf(previewModels, previewUi).forEach { src ->
            assertThat(src).doesNotContain("ExecutingViewModel")
            assertThat(src).doesNotContain("HabitDao")
            assertThat(src).doesNotContain("BillingClient")
            assertThat(src).doesNotContain("AppWidgetManager")
        }
    }
}

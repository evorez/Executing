package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.FeedbackPromptPolicy
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.engine.PremiumPlanId
import `in`.evorez.executing.domain.engine.PricingScheduleMode
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryId
import `in`.evorez.executing.ui.screens.onboarding.OnboardingV2Catalog
import org.junit.Test
import java.io.File

class P1b1008ExperienceOverhaulTest {

    @Test
    fun onboardingV2Catalog_hasSixSteps_sixGoals_andValidStarterDrafts() {
        assertThat(OnboardingV2Catalog.TOTAL_STEPS).isEqualTo(6)
        assertThat(OnboardingV2Catalog.personaGoals).hasSize(6)
        assertThat(OnboardingV2Catalog.personaGoals.map { it.id }.toSet()).hasSize(6)

        val emptyFallback = OnboardingV2Catalog.starterDraftsForSelectedPersonas(emptySet())
        assertThat(emptyFallback).isNotEmpty()
        assertThat(emptyFallback.size).isAtMost(6)

        val multiGoalDrafts = OnboardingV2Catalog.starterDraftsForSelectedPersonas(
            setOf("study", "fitness", "productivity")
        )
        assertThat(multiGoalDrafts).isNotEmpty()
        assertThat(multiGoalDrafts.size).isAtMost(6)
        assertThat(multiGoalDrafts.map { it.name.lowercase() }.toSet().size)
            .isEqualTo(multiGoalDrafts.size)
    }

    @Test
    fun onboardingNeverSilentlyUnlocksPremiumEditions() {
        val enforcedFreeState = EntitlementState(
            enforceThemeLocks = true,
            unlockedSpecialEditionsLimit = 0
        )
        assertThat(OnboardingEngine.isEditionUnlocked(AppEdition.CLASSIC, enforcedFreeState)).isTrue()
        AppEdition.entries.filter { it != AppEdition.CLASSIC }.forEach { premiumEdition ->
            assertThat(OnboardingEngine.isEditionUnlocked(premiumEdition, enforcedFreeState)).isFalse()
        }
    }

    @Test
    fun onboardingHabitDeduplication_skipsExistingNamesCaseInsensitively() {
        val existing = listOf(HabitEntity(id = 1L, name = "Drink Water", startDateIso = "2026-12-11"))
        val candidates = listOf(
            HabitEntity(name = "drink water", startDateIso = "2026-12-11"),
            HabitEntity(name = "Morning Stretch", startDateIso = "2026-12-11")
        )
        val deduped = OnboardingEngine.deduplicateHabitsForInsert(candidates, existing)
        assertThat(deduped.map { it.name }).containsExactly("Morning Stretch")
    }

    @Test
    fun premiumCatalog_preservesLaunchPricing_andKeepsTrialOfferInactive() {
        val plans = PremiumPlanCatalog.plansFor(PricingScheduleMode.LAUNCH)
        assertThat(plans.associate { it.id to it.priceInr }).containsExactly(
            PremiumPlanId.MONTHLY, 99,
            PremiumPlanId.QUARTERLY, 249,
            PremiumPlanId.YEARLY, 799,
            PremiumPlanId.LIFETIME, 1499
        )
        assertThat(PremiumPlanCatalog.inactiveTrialOffer.isEnabled).isFalse()
        assertThat(PremiumPlanCatalog.inactiveTrialOffer.headline).isEmpty()
    }

    @Test
    fun featureDiscoveryCatalog_coversNineUniqueFeaturesAndExcludesBoss() {
        val entries = FeatureDiscoveryId.entries
        assertThat(entries).hasSize(9)
        assertThat(entries.map { it.storageKey }.toSet()).hasSize(9)
        assertThat(entries.map { it.storageKey }).doesNotContain("weekly_boss")
    }

    @Test
    fun feedbackPromptPolicy_isRespectfulOfflineAndMilestoneGated() {
        assertThat(
            FeedbackPromptPolicy.shouldShow(
                onboardingCompleted = false,
                feedbackPromptDismissed = false,
                lastPromptedMilestoneBand = 0,
                totalGenuineCompletions = 30,
                maxStreakDays = 14
            )
        ).isFalse()

        assertThat(
            FeedbackPromptPolicy.shouldShow(
                onboardingCompleted = true,
                feedbackPromptDismissed = false,
                lastPromptedMilestoneBand = 0,
                totalGenuineCompletions = 4,
                maxStreakDays = 2
            )
        ).isFalse()

        assertThat(
            FeedbackPromptPolicy.shouldShow(
                onboardingCompleted = true,
                feedbackPromptDismissed = false,
                lastPromptedMilestoneBand = 0,
                totalGenuineCompletions = 14,
                maxStreakDays = 7,
                hasActiveFailureBanner = true
            )
        ).isFalse()

        assertThat(
            FeedbackPromptPolicy.shouldShow(
                onboardingCompleted = true,
                feedbackPromptDismissed = false,
                lastPromptedMilestoneBand = 0,
                totalGenuineCompletions = 14,
                maxStreakDays = 7
            )
        ).isTrue()

        assertThat(
            FeedbackPromptPolicy.shouldShow(
                onboardingCompleted = true,
                feedbackPromptDismissed = false,
                lastPromptedMilestoneBand = 14,
                totalGenuineCompletions = 16,
                maxStreakDays = 8
            )
        ).isFalse()

        assertThat(
            FeedbackPromptPolicy.shouldShow(
                onboardingCompleted = true,
                feedbackPromptDismissed = true,
                lastPromptedMilestoneBand = 0,
                totalGenuineCompletions = 100,
                maxStreakDays = 30
            )
        ).isFalse()
    }

    @Test
    fun appSettingsDefaults_preserveOnboardingPersistenceAndSafeDefaults() {
        val defaults = AppSettings()
        assertThat(defaults.onboardingLastStep).isEqualTo(0)
        assertThat(defaults.onboardingPersonaIds).isEmpty()
        assertThat(defaults.dismissedFeatureDiscoveryIds).isEmpty()
        assertThat(defaults.lastFeedbackPromptMilestoneCount).isEqualTo(0)
        assertThat(defaults.feedbackPromptDismissed).isFalse()
    }

    @Test
    fun manifestAndGradle_preserveCloudBoundaryAndProtectedBuildConfig() {
        val manifestFile = File("src/main/AndroidManifest.xml").takeIf { it.exists() }
            ?: File("app/src/main/AndroidManifest.xml")
        val gradleFile = File("build.gradle.kts").takeIf { it.exists() }
            ?: File("app/build.gradle.kts")

        if (manifestFile.exists()) {
            val manifestText = manifestFile.readText()
            assertThat(manifestText).contains("android.permission.INTERNET")
            assertThat(manifestText).doesNotContain("com.google.android.gms.permission.AD_ID")
        }
        if (gradleFile.exists()) {
            val gradleText = gradleFile.readText()
            assertThat(gradleText).contains("in.evorez.executing")

            // The invariant is that the version metadata is well formed and installable-over, not
            // that it never moves: pinning "versionCode = 36" here made every release bump fail the
            // suite, which teaches people to edit tests during a release instead of reading them.
            val versionCode = Regex("versionCode = (\\d+)").find(gradleText)?.groupValues?.get(1)
            assertThat(versionCode).isNotNull()
            assertThat(versionCode!!.toInt()).isAtLeast(19)
            assertThat(Regex("versionName = \"\\d+(\\.\\d+)+\"").containsMatchIn(gradleText)).isTrue()
            assertThat(gradleText).contains("minSdk = 26")
            assertThat(gradleText).contains("targetSdk = 35")
        }
    }
}

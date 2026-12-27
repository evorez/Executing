package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.entitlement.FocusPremiumPolicy
import `in`.evorez.executing.domain.entitlement.InternalAccessPolicy
import `in`.evorez.executing.domain.entitlement.RestorePurchasesOutcome
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * P2 — Free/Premium separation.
 *
 * P14 note: this build is an **internal full-access build** (`InternalAccessPolicy.FULL_PRO_UNLOCK`),
 * so [EntitlementManager] publishes [EntitlementManager.PRO_BASELINE] instead of
 * [EntitlementManager.FREE_BASELINE]. The Free-tier guarantees are therefore still proven — but at
 * the layer that owns them, [EntitlementResolver], which the switch never touches. Tests that can
 * only make sense in a normal build are skipped explicitly with [assumeTrue] instead of being
 * weakened.
 */
class P2EntitlementManagerTest {

    private val now = 1_800_000_000_000L

    /** `true` while the internal full-access switch is on (see [InternalAccessPolicy]). */
    private val internalUnlock: Boolean get() = InternalAccessPolicy.FULL_PRO_UNLOCK

    /** Access tier a build publishes when nothing has been purchased or earned. */
    private val expectedNoGrantTier: AccessTier
        get() = if (internalUnlock) AccessTier.FULL_PREMIUM else AccessTier.FREE

    @Before
    fun setUp() {
        EntitlementManager.resetForSession()
    }

    @After
    fun tearDown() {
        EntitlementManager.resetForSession()
    }

    private fun premiumRewardRow(): RewardRecordEntity = RewardRecordEntity(
        rewardId = "reward_30d_full_premium",
        milestoneId = "milestone_30d",
        rewardType = RewardType.TEMPORARY_PREMIUM,
        entitlementTier = AccessTier.FULL_PREMIUM,
        durationDays = 30,
        status = RewardLifecycleStatus.ACTIVE,
        earnedAtMillis = now - 86_400_000L,
        claimedAtMillis = now - 86_400_000L,
        activatedAtMillis = now - 86_400_000L,
        expiresAtMillis = now + 29L * 86_400_000L,
        updatedAtMillis = now - 86_400_000L
    )

    private fun billingGrant(grantId: String, lifetime: Boolean = false) = EntitlementGrant(
        grantId = grantId,
        sourceType = EntitlementSourceType.GOOGLE_PLAY_SUBSCRIPTION,
        tier = AccessTier.FULL_PREMIUM,
        isLifetime = lifetime,
        startsAtMillis = now - 1_000L,
        expiresAtMillis = if (lifetime) null else now + 86_400_000L
    )

    private object TrustedTestAuthority : EntitlementAuthority {
        override val isTrustedAuthorityAvailable: Boolean = true

        override fun authorizeBillingGrant(
            grant: EntitlementGrant,
            nowMillis: Long
        ): EntitlementGrant = grant

        override fun authorizeTemporaryRewardGrant(
            record: RewardRecordEntity,
            nowMillis: Long
        ): EntitlementGrant? = null
    }

    // ---------------------------------------------------------------------------------------
    // Baseline published by the manager follows the access policy
    // ---------------------------------------------------------------------------------------

    @Test
    fun publishedBaselineFollowsTheAccessPolicy() {
        val baseline = EntitlementManager.baselineState
        val state = EntitlementManager.currentState

        assertThat(state.effectiveTier).isEqualTo(baseline.effectiveTier)
        assertThat(EntitlementManager.isPremium).isEqualTo(baseline.effectiveTier == AccessTier.FULL_PREMIUM)
        assertThat(EntitlementManager.canCustomizeWidgets).isEqualTo(baseline.canCustomizeWidgets)

        // Whatever the policy says, the manager, the resolver-shaped baseline and the widget policy
        // must all agree — no screen can disagree with another.
        AppEdition.entries.forEach { edition ->
            assertThat(EntitlementManager.isEditionAccessible(edition))
                .isEqualTo(baseline.isEditionAccessible(edition))
        }
        assertThat(
            WidgetCustomizationPolicy.isCustomizationEnabled(
                AppSettings(widgetCustomizationEnabled = true)
            )
        ).isEqualTo(baseline.canCustomizeWidgets)
    }

    @Test
    fun proBaselineItselfIsFullyUnlocked() {
        val pro = EntitlementManager.PRO_BASELINE

        assertThat(pro.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(pro.isLifetime).isTrue()
        assertThat(pro.adsEnabled).isFalse()
        assertThat(pro.maxActiveTasks).isNull()
        assertThat(pro.canCustomizeWidgets).isTrue()
        assertThat(pro.hasTrustedEntitlementAuthority).isTrue()
        assertThat(pro.unlockedSpecialEditionsLimit).isEqualTo(Int.MAX_VALUE)
        // All six design editions are reachable.
        AppEdition.entries.forEach { edition ->
            assertThat(pro.isEditionAccessible(edition)).isTrue()
        }
    }

    @Test
    fun internalBuildUnlocksEveryProSurface() {
        assumeTrue(internalUnlock)

        // A sign-out baseline, no purchases, no rewards at all.
        val state = EntitlementManager.currentState

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(EntitlementManager.isPremium).isTrue()
        assertThat(EntitlementManager.canCustomizeWidgets).isTrue()
        assertThat(WidgetCustomizationPolicy.isCustomizationEnabled(AppSettings(widgetCustomizationEnabled = true))).isTrue()
        AppEdition.entries.forEach { edition ->
            assertThat(EntitlementManager.isEditionAccessible(edition)).isTrue()
        }
        // Focus Premium surfaces (Distraction Shield, custom profiles, Quick Settings tile).
        assertThat(FocusPremiumPolicy.canUseDistractionShield()).isTrue()
        assertThat(FocusPremiumPolicy.canCreateCustomProfiles()).isTrue()
        assertThat(FocusPremiumPolicy.canUseQuickTile()).isTrue()
    }

    @Test
    fun internalUnlockIsIdentityWhenTheSwitchIsOff() {
        // The policy function itself is total: off → untouched, on → full Pro access.
        val free = EntitlementManager.FREE_BASELINE
        val applied = EntitlementManager.applyInternalUnlock(free)

        if (internalUnlock) {
            assertThat(applied.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
            assertThat(applied.canCustomizeWidgets).isTrue()
        } else {
            assertThat(applied).isEqualTo(free)
        }
    }

    // ---------------------------------------------------------------------------------------
    // The Free rules themselves — proven on the resolver, which the internal switch never touches
    // ---------------------------------------------------------------------------------------

    @Test
    fun resolverKeepsAFreshAccountFreeAndLocksEveryPremiumSurface() {
        val resolved = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            featureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED,
            authority = ProductionEntitlementAuthority,
            nowMillis = now
        )

        assertThat(resolved.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(resolved.adsEnabled).isTrue()
        assertThat(resolved.isEditionAccessible(AppEdition.CLASSIC)).isTrue()
        assertThat(resolved.isEditionAccessible(AppEdition.VERTEX)).isFalse()
        assertThat(resolved.isEditionAccessible(AppEdition.AURA)).isFalse()
        assertThat(resolved.canCustomizeWidgets).isFalse()

        // The Free baseline published by a normal build is locked down even before the first resolve.
        val freeBaseline = EntitlementManager.FREE_BASELINE
        assertThat(freeBaseline.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(freeBaseline.enforceThemeLocks).isTrue()
        assertThat(freeBaseline.unlockedSpecialEditionsLimit).isEqualTo(0)
        assertThat(freeBaseline.canCustomizeWidgets).isFalse()
        assertThat(freeBaseline.isEditionAccessible(AppEdition.AURA)).isFalse()
    }

    @Test
    fun productionConfigEnforcesThemeAndWidgetLocksButNotTaskPaywall() {
        val config = EntitlementManager.FEATURE_CONFIG
        assertThat(config.enforceThemeLocks).isTrue()
        assertThat(config.enforceWidgetCustomizationLock).isTrue()
        assertThat(config.enforceTaskLimits).isFalse()
    }

    @Test
    fun unverifiedRewardRowsCannotUnlockPremium() {
        val state = EntitlementResolver.resolve(
            rewardRecords = listOf(premiumRewardRow()),
            featureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED,
            authority = ProductionEntitlementAuthority,
            nowMillis = now
        )

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(state.hasTrustedEntitlementAuthority).isFalse()
        assertThat(state.isEditionAccessible(AppEdition.AURA)).isFalse()
        assertThat(state.canCustomizeWidgets).isFalse()
    }

    @Test
    fun premiumOnlyArrivesThroughAnAuthorisedGrant() {
        val snapshot = PlayBillingEntitlementSnapshot(
            activeBillingGrants = listOf(billingGrant("play-grant-1")),
            isBillingAuthoritative = true
        )

        val granted = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            billingSnapshot = snapshot,
            featureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED,
            authority = TrustedTestAuthority,
            nowMillis = now
        )
        assertThat(granted.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(granted.isEditionAccessible(AppEdition.AURA)).isTrue()
        assertThat(granted.canCustomizeWidgets).isTrue()

        // The manager publishes the granted access (elevated further in an internal build).
        val managed = EntitlementManager.recompute(
            rewardRecords = emptyList(),
            billingSnapshot = snapshot,
            authority = TrustedTestAuthority,
            nowMillis = now
        )
        assertThat(managed.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)

        // Without the grant, the resolver falls back honestly instead of crashing.
        val downgraded = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            featureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED,
            authority = TrustedTestAuthority,
            nowMillis = now + 200L * 86_400_000L
        )
        assertThat(downgraded.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(downgraded.isEditionAccessible(AppEdition.AURA)).isFalse()
        assertThat(downgraded.canCustomizeWidgets).isFalse()
        assertThat(EntitlementManager.fallbackEditionFor(AppEdition.AURA))
            .isEqualTo(if (internalUnlock) AppEdition.AURA else AppEdition.CLASSIC)
    }

    @Test
    fun restorePurchasesReportsThisBuildsTruth() {
        val outcome = EntitlementManager.restorePurchases()

        if (internalUnlock) {
            assertThat(outcome).isInstanceOf(RestorePurchasesOutcome.AlreadyPremium::class.java)
            assertThat(outcome.message).contains("active")
        } else {
            assertThat(outcome).isInstanceOf(RestorePurchasesOutcome.NoVerifiedBilling::class.java)
            assertThat(outcome.message).contains("Free")
        }
        assertThat(EntitlementManager.isPremium).isEqualTo(internalUnlock)
    }

    @Test
    fun resetForSessionReturnsToThePolicyBaseline() {
        EntitlementManager.recompute(
            rewardRecords = emptyList(),
            billingSnapshot = PlayBillingEntitlementSnapshot(
                activeBillingGrants = listOf(billingGrant("play-grant-2", lifetime = true)),
                isBillingAuthoritative = true
            ),
            authority = TrustedTestAuthority,
            nowMillis = now
        )
        assertThat(EntitlementManager.isPremium).isTrue()

        EntitlementManager.resetForSession()

        assertThat(EntitlementManager.currentState.effectiveTier).isEqualTo(expectedNoGrantTier)
        assertThat(EntitlementManager.canCustomizeWidgets)
            .isEqualTo(EntitlementManager.baselineState.canCustomizeWidgets)
        assertThat(EntitlementManager.isEditionAccessible(AppEdition.NEON))
            .isEqualTo(EntitlementManager.baselineState.isEditionAccessible(AppEdition.NEON))
    }
}

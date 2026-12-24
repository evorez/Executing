package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.entitlement.RestorePurchasesOutcome
import `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy
import `in`.evorez.executing.data.preferences.AppSettings
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * P2 — Free/Premium separation.
 *
 * Proves the guarantees the owner asked for:
 *  - a fresh install, and every sign-out, start Free,
 *  - nothing local (reward rows, preferences, restore taps) can move the tier,
 *  - Premium can only arrive through [EntitlementManager.recompute] + a trusted authority,
 *  - losing Premium falls back safely (Classic edition, read-only widgets) instead of breaking.
 */
class P2EntitlementManagerTest {

    private val now = 1_800_000_000_000L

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

    @Test
    fun freshInstallStartsFreeAndLocksEveryPremiumSurface() {
        assertThat(EntitlementManager.isPremium).isFalse()
        assertThat(EntitlementManager.currentState.effectiveTier).isEqualTo(AccessTier.FREE)

        // Classic stays available; every special edition is locked.
        assertThat(EntitlementManager.isEditionAccessible(AppEdition.CLASSIC)).isTrue()
        assertThat(EntitlementManager.isEditionAccessible(AppEdition.VERTEX)).isFalse()
        assertThat(EntitlementManager.isEditionAccessible(AppEdition.AURA)).isFalse()

        assertThat(EntitlementManager.canCustomizeWidgets).isFalse()
        assertThat(WidgetCustomizationPolicy.isCustomizationEnabled(AppSettings(widgetCustomizationEnabled = true))).isFalse()

        // The cold-start baseline itself must already be locked down (no premium first frame).
        val baseline = EntitlementManager.FREE_BASELINE
        assertThat(baseline.enforceThemeLocks).isTrue()
        assertThat(baseline.unlockedSpecialEditionsLimit).isEqualTo(0)
        assertThat(baseline.canCustomizeWidgets).isFalse()
        assertThat(baseline.isEditionAccessible(AppEdition.AURA)).isFalse()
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
        val state = EntitlementManager.recompute(
            rewardRecords = listOf(premiumRewardRow()),
            nowMillis = now
        )

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(state.hasTrustedEntitlementAuthority).isFalse()
        assertThat(EntitlementManager.isPremium).isFalse()
        assertThat(EntitlementManager.isEditionAccessible(AppEdition.AURA)).isFalse()
        assertThat(EntitlementManager.canCustomizeWidgets).isFalse()
    }

    @Test
    fun premiumOnlyArrivesThroughManagerRecomputeWithTrustedGrant() {
        val state = EntitlementManager.recompute(
            rewardRecords = emptyList(),
            billingSnapshot = PlayBillingEntitlementSnapshot(
                activeBillingGrants = listOf(
                    EntitlementGrant(
                        grantId = "play-grant-1",
                        sourceType = EntitlementSourceType.GOOGLE_PLAY_SUBSCRIPTION,
                        tier = AccessTier.FULL_PREMIUM,
                        isLifetime = false,
                        startsAtMillis = now - 1_000L,
                        expiresAtMillis = now + 86_400_000L
                    )
                ),
                isBillingAuthoritative = true
            ),
            authority = TrustedTestAuthority,
            nowMillis = now
        )

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(EntitlementManager.isPremium).isTrue()
        assertThat(EntitlementManager.isEditionAccessible(AppEdition.AURA)).isTrue()
        assertThat(EntitlementManager.canCustomizeWidgets).isTrue()
        assertThat(WidgetCustomizationPolicy.isCustomizationEnabled(AppSettings(widgetCustomizationEnabled = true))).isTrue()

        // Losing the grant must fall back, not crash and not leave a premium-only edition active.
        val downgraded = EntitlementManager.recompute(
            rewardRecords = emptyList(),
            nowMillis = now + 200L * 86_400_000L
        )
        assertThat(downgraded.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(EntitlementManager.fallbackEditionFor(AppEdition.AURA)).isEqualTo(AppEdition.CLASSIC)
        assertThat(WidgetCustomizationPolicy.isCustomizationEnabled(AppSettings(widgetCustomizationEnabled = true))).isFalse()
    }

    @Test
    fun restorePurchasesReportsStateAndNeverGrantsPremium() {
        val outcome = EntitlementManager.restorePurchases()

        assertThat(outcome).isInstanceOf(RestorePurchasesOutcome.NoVerifiedBilling::class.java)
        assertThat(outcome.message).contains("Free")
        assertThat(EntitlementManager.isPremium).isFalse()
        assertThat(EntitlementManager.currentState.effectiveTier).isEqualTo(AccessTier.FREE)
    }

    @Test
    fun resetForSessionReturnsToFreeAfterSignOut() {
        EntitlementManager.recompute(
            rewardRecords = emptyList(),
            billingSnapshot = PlayBillingEntitlementSnapshot(
                activeBillingGrants = listOf(
                    EntitlementGrant(
                        grantId = "play-grant-2",
                        sourceType = EntitlementSourceType.GOOGLE_PLAY_SUBSCRIPTION,
                        tier = AccessTier.FULL_PREMIUM,
                        isLifetime = true,
                        startsAtMillis = now - 1_000L
                    )
                ),
                isBillingAuthoritative = true
            ),
            authority = TrustedTestAuthority,
            nowMillis = now
        )
        assertThat(EntitlementManager.isPremium).isTrue()

        EntitlementManager.resetForSession()

        assertThat(EntitlementManager.isPremium).isFalse()
        assertThat(EntitlementManager.canCustomizeWidgets).isFalse()
        assertThat(EntitlementManager.isEditionAccessible(AppEdition.NEON)).isFalse()
    }
}

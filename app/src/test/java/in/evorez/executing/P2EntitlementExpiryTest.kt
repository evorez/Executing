package `in`.evorez.executing

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * P2 · purchase-based unlocking and expiration handling, end to end **except** the Play round-trip
 * (that needs a license tester on a real account — owner action).
 *
 * Everything below is the production resolver with the enforced policy:
 *  - a paid, unexpired grant unlocks,
 *  - an expired grant unlocks nothing,
 *  - the expiry boundary is exclusive (`now == expiresAt` is already expired),
 *  - a purchase that starts in the future does not unlock early,
 *  - and, as shipped, local reward rows cannot unlock production Premium on their own, because
 *    [ProductionEntitlementAuthority] refuses to authorise them.
 */
class P2EntitlementExpiryTest {

    private val hour = 3_600_000L
    private val now = 1_800_000_000_000L
    private val config = EntitlementFeatureConfig.PRODUCTION_ENFORCED

    /** A stand-in for Google Play's server-side verdict: it vouches for whatever it is handed. */
    private object TrustedTestAuthority : EntitlementAuthority {
        override val isTrustedAuthorityAvailable: Boolean = true
        override fun authorizeBillingGrant(grant: EntitlementGrant, nowMillis: Long): EntitlementGrant = grant
        override fun authorizeTemporaryRewardGrant(record: RewardRecordEntity, nowMillis: Long): EntitlementGrant? = null
    }

    private fun grant(
        expiresAtMillis: Long?,
        startsAtMillis: Long = 0L,
        tier: AccessTier = AccessTier.FULL_PREMIUM,
        lifetime: Boolean = false
    ) = EntitlementGrant(
        grantId = "play:sub:1",
        sourceType = EntitlementSourceType.GOOGLE_PLAY_SUBSCRIPTION,
        tier = tier,
        isLifetime = lifetime,
        startsAtMillis = startsAtMillis,
        expiresAtMillis = expiresAtMillis
    )

    private fun resolve(
        grant: EntitlementGrant,
        authority: EntitlementAuthority = TrustedTestAuthority,
        nowMillis: Long = now
    ) = EntitlementResolver.resolve(
        rewardRecords = emptyList(),
        billingSnapshot = PlayBillingEntitlementSnapshot(
            activeBillingGrants = listOf(grant),
            isBillingAuthoritative = true
        ),
        featureConfig = config,
        authority = authority,
        nowMillis = nowMillis
    )

    @Test
    fun `an active paid grant unlocks premium and every gated surface`() {
        val state = resolve(grant(expiresAtMillis = now + 24 * hour))

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(state.adsEnabled).isFalse()
        assertThat(state.canCustomizeWidgets).isTrue()
        AppEdition.entries.forEach { assertThat(state.isEditionAccessible(it)).isTrue() }
    }

    @Test
    fun `an expired grant unlocks nothing`() {
        val state = resolve(grant(expiresAtMillis = now - hour))

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(state.activeGrants).isEmpty()
        assertThat(state.canCustomizeWidgets).isFalse()
        assertThat(state.isEditionAccessible(AppEdition.NEON)).isFalse()
    }

    @Test
    fun `the expiry boundary is exclusive - the moment it expires, it is gone`() {
        val stillValid = resolve(grant(expiresAtMillis = now + 1L))
        val exactlyNow = resolve(grant(expiresAtMillis = now))

        assertThat(stillValid.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(exactlyNow.effectiveTier).isEqualTo(AccessTier.FREE)
    }

    @Test
    fun `a purchase that starts in the future does not unlock early`() {
        val state = resolve(grant(expiresAtMillis = now + 30 * hour, startsAtMillis = now + hour))
        assertThat(state.effectiveTier).isEqualTo(AccessTier.FREE)
    }

    @Test
    fun `a lifetime purchase never expires`() {
        val state = resolve(grant(expiresAtMillis = null, lifetime = true))
        assertThat(state.effectiveTier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(state.isLifetime).isTrue()
    }

    @Test
    fun `a premium-lite grant unlocks the edition allowance but keeps ads`() {
        val state = resolve(grant(expiresAtMillis = now + hour, tier = AccessTier.PREMIUM_LITE))

        assertThat(state.effectiveTier).isEqualTo(AccessTier.PREMIUM_LITE)
        assertThat(state.adsEnabled).isTrue()
        assertThat(state.unlockedSpecialEditionsLimit).isEqualTo(config.premiumLiteSpecialEditionsCount)
        assertThat(state.canCustomizeWidgets).isTrue()
    }

    @Test
    fun `as shipped, an unverified claim cannot unlock production premium`() {
        // Same snapshot, but resolved through the authority the app actually ships.
        val state = resolve(grant(expiresAtMillis = now + 24 * hour), authority = ProductionEntitlementAuthority)

        assertThat(state.effectiveTier).isEqualTo(AccessTier.FREE)
        assertThat(state.hasTrustedEntitlementAuthority).isFalse()
        assertThat(state.canCustomizeWidgets).isFalse()
    }

    @Test
    fun `a non-authoritative billing snapshot is ignored entirely`() {
        val state = EntitlementResolver.resolve(
            rewardRecords = emptyList(),
            billingSnapshot = PlayBillingEntitlementSnapshot(
                activeBillingGrants = listOf(grant(expiresAtMillis = now + hour)),
                isBillingAuthoritative = false
            ),
            featureConfig = config,
            authority = TrustedTestAuthority,
            nowMillis = now
        )
        assertThat(state.effectiveTier).isEqualTo(AccessTier.FREE)
    }
}

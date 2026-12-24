package `in`.evorez.executing.domain

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.domain.engine.BillingEntitlementInput
import `in`.evorez.executing.domain.engine.BillingSignal
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementGrant
import `in`.evorez.executing.domain.engine.EntitlementManager
import `in`.evorez.executing.domain.engine.EntitlementSourceType
import `in`.evorez.executing.domain.engine.ExecutingFeature
import `in`.evorez.executing.domain.engine.FeatureAccess
import `in`.evorez.executing.domain.engine.FeatureAccessPolicy
import `in`.evorez.executing.domain.engine.MembershipState
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.model.AccessTier
import org.junit.Test

/**
 * Sprint 1 — Free/Premium separation (requirements 24–27, 30).
 *
 * Owner decision under test: Executing is Free for everybody, including the owner, until a
 * legitimate purchase is verified. There is no e-mail allow-list and no hidden owner switch —
 * the resolver's inputs do not even contain an e-mail address.
 */
class EntitlementManagerTest {

    private val now = 1_700_000_000_000L

    private object TrustedAuthority : EntitlementAuthority {
        override val isTrustedAuthorityAvailable: Boolean = true
        override fun authorizeBillingGrant(grant: EntitlementGrant, nowMillis: Long): EntitlementGrant? = grant
        override fun authorizeTemporaryRewardGrant(
            record: RewardRecordEntity,
            nowMillis: Long
        ): EntitlementGrant? = null
    }

    private fun lifetimeGrant() = EntitlementGrant(
        grantId = "grant-lifetime",
        sourceType = EntitlementSourceType.LIFETIME_PURCHASE,
        tier = AccessTier.FULL_PREMIUM,
        isLifetime = true,
        startsAtMillis = 0L,
        expiresAtMillis = null
    )

    @Test
    fun `a new installation is Free`() {
        val membership = EntitlementManager.resolve(nowMillis = now)

        assertThat(membership.state).isEqualTo(MembershipState.FREE)
        assertThat(membership.tier).isEqualTo(AccessTier.FREE)
        assertThat(membership.isActive).isFalse()
        assertThat(membership.isPremium).isFalse()
    }

    @Test
    fun `the owner is Free as well - no e-mail or owner input exists`() {
        // The resolver signature takes billing, rewards, config, authority and time only.
        // Passing a "known owner" identity is impossible by construction, which is what makes
        // the old e-mail based unlock impossible to reintroduce without changing this API.
        val membership = EntitlementManager.resolve(
            billing = BillingEntitlementInput(),
            nowMillis = now
        )
        assertThat(membership.isActive).isFalse()
        assertThat(EntitlementManager.label(membership)).isEqualTo("Free")
    }

    @Test
    fun `a pending purchase never grants premium`() {
        val membership = EntitlementManager.resolve(
            billing = BillingEntitlementInput(signal = BillingSignal.PENDING),
            nowMillis = now
        )

        assertThat(membership.state).isEqualTo(MembershipState.PURCHASE_PENDING)
        assertThat(membership.isActive).isFalse()
    }

    @Test
    fun `a revoked purchase reports revoked and grants nothing`() {
        val membership = EntitlementManager.resolve(
            billing = BillingEntitlementInput(signal = BillingSignal.REVOKED, grants = listOf(lifetimeGrant())),
            authority = TrustedAuthority,
            nowMillis = now
        )

        assertThat(membership.state).isEqualTo(MembershipState.PREMIUM_REVOKED)
        assertThat(membership.isActive).isFalse()
    }

    @Test
    fun `an ended subscription falls back to Free`() {
        val membership = EntitlementManager.resolve(
            billing = BillingEntitlementInput(signal = BillingSignal.EXPIRED),
            nowMillis = now
        )

        assertThat(membership.state).isEqualTo(MembershipState.PREMIUM_EXPIRED)
        assertThat(membership.tier).isEqualTo(AccessTier.FREE)
        assertThat(membership.isActive).isFalse()
    }

    @Test
    fun `purchases without a trusted authority stay unverified`() {
        val membership = EntitlementManager.resolve(
            billing = BillingEntitlementInput(
                signal = BillingSignal.ACTIVE,
                grants = listOf(lifetimeGrant()),
                authoritative = true
            ),
            authority = ProductionEntitlementAuthority,
            nowMillis = now
        )

        assertThat(membership.state).isEqualTo(MembershipState.VERIFICATION_UNAVAILABLE)
        assertThat(membership.isActive).isFalse()
    }

    @Test
    fun `a verified purchase activates premium`() {
        val membership = EntitlementManager.resolve(
            billing = BillingEntitlementInput(
                signal = BillingSignal.ACTIVE,
                grants = listOf(lifetimeGrant()),
                authoritative = true
            ),
            authority = TrustedAuthority,
            nowMillis = now
        )

        assertThat(membership.state).isEqualTo(MembershipState.PREMIUM_ACTIVE)
        assertThat(membership.tier).isEqualTo(AccessTier.FULL_PREMIUM)
        assertThat(membership.isActive).isTrue()
        assertThat(membership.isLifetime).isTrue()
    }

    @Test
    fun `premium locking survives a restart because no local flag exists`() {
        // Nothing is persisted locally to unlock premium: resolving twice with the same
        // production inputs is idempotent and always Free.
        repeat(3) {
            val membership = EntitlementManager.resolve(nowMillis = now)
            assertThat(membership.state).isEqualTo(MembershipState.FREE)
        }
    }

    @Test
    fun `restoring a backup cannot unlock premium`() {
        // Restore restores rows, not entitlements. A reward row without a trusted authority
        // still resolves to Free.
        val reward = RewardRecordEntity(
            rewardId = "restored-reward",
            milestoneId = "milestone-1",
            rewardType = `in`.evorez.executing.domain.model.RewardType.TEMPORARY_PREMIUM,
            status = `in`.evorez.executing.domain.model.RewardLifecycleStatus.ACTIVE,
            verificationStatus = `in`.evorez.executing.domain.model.RewardVerificationStatus.TRUSTED_VERIFIED,
            verificationProofId = "proof",
            activatedAtMillis = now - 1_000L,
            expiresAtMillis = now + 86_400_000L
        )

        val membership = EntitlementManager.resolve(
            rewardRecords = listOf(reward),
            authority = ProductionEntitlementAuthority,
            nowMillis = now
        )

        assertThat(membership.isActive).isFalse()
        assertThat(membership.tier).isEqualTo(AccessTier.FREE)
    }

    @Test
    fun `essential free functionality is never locked`() {
        val membership = EntitlementManager.resolve(nowMillis = now)

        val essentials = listOf(
            ExecutingFeature.CORE_HABIT_TRACKING,
            ExecutingFeature.TASKS_AND_CALENDAR,
            ExecutingFeature.BASIC_ROUTINES_AND_GOALS,
            ExecutingFeature.BASIC_FOCUS,
            ExecutingFeature.BASIC_JOURNAL,
            ExecutingFeature.ESSENTIAL_INSIGHTS,
            ExecutingFeature.GOOGLE_SIGN_IN,
            ExecutingFeature.DRIVE_BACKUP,
            ExecutingFeature.ENCRYPTED_BACKUP_AND_RESTORE,
            ExecutingFeature.APP_LOCK,
            ExecutingFeature.PERSONAL_DATA_ACCESS,
            ExecutingFeature.PRIVACY_CONTROLS,
            ExecutingFeature.DATA_EXPORT
        )
        essentials.forEach { feature ->
            assertThat(feature.isAlwaysFree).isTrue()
            assertThat(FeatureAccessPolicy.isAvailable(feature, membership)).isTrue()
        }
    }

    @Test
    fun `no new paywalls are introduced while enforcement is disabled`() {
        val membership = EntitlementManager.resolve(nowMillis = now)

        ExecutingFeature.entries.filter { it.isPremium }.forEach { feature ->
            assertThat(FeatureAccessPolicy.accessFor(feature, membership, EntitlementFeatureConfig()))
                .isEqualTo(FeatureAccess.ENABLED)
        }
    }

    @Test
    fun `enforcing the task limit locks only premium classified functionality`() {
        val config = EntitlementFeatureConfig(enforceTaskLimits = true)
        val free = EntitlementManager.resolve(featureConfig = config, nowMillis = now)

        assertThat(FeatureAccessPolicy.accessFor(ExecutingFeature.UNLIMITED_ACTIVE_TASKS, free, config))
            .isEqualTo(FeatureAccess.LOCKED)
        assertThat(FeatureAccessPolicy.isAvailable(ExecutingFeature.CORE_HABIT_TRACKING, free, config))
            .isTrue()
    }

    @Test
    fun `premium members keep functionality while enforcement is enabled`() {
        val config = EntitlementFeatureConfig(enforceTaskLimits = true, enforceThemeLocks = true)
        val premium = EntitlementManager.resolve(
            billing = BillingEntitlementInput(
                signal = BillingSignal.ACTIVE,
                grants = listOf(lifetimeGrant()),
                authoritative = true
            ),
            authority = TrustedAuthority,
            featureConfig = config,
            nowMillis = now
        )

        assertThat(FeatureAccessPolicy.isAvailable(ExecutingFeature.UNLIMITED_ACTIVE_TASKS, premium, config))
            .isTrue()
        assertThat(FeatureAccessPolicy.isAvailable(ExecutingFeature.SPECIAL_DESIGN_EDITIONS, premium, config))
            .isTrue()
    }
}

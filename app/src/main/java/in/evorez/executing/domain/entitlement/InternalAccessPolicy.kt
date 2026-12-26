package `in`.evorez.executing.domain.entitlement

/**
 * P14 — **internal build switch: full Executing Pro access.**
 *
 * The owner needs a signed internal build in which every Pro surface works on a real device before
 * the Play Console products exist. This object is the single, explicit switch that does it.
 *
 * What it changes:
 *  - [EntitlementManager] publishes a **Pro baseline** instead of the Free baseline (cold start,
 *    sign-out and every `recompute`), so the tier, the six design editions, the Distraction Shield,
 *    custom focus profiles, pro icons, multi-timetables, advanced widgets and deep insights all
 *    resolve as unlocked.
 *  - The one-time widget preference (see `PreferencesRepository.applyInternalFullAccessMigrationOnce`)
 *    is turned on, because "advanced widgets" also needs the in-app customization toggle.
 *
 * What it deliberately does **not** change:
 *  - the architecture: [EntitlementManager] is still the only Free/Pro authority, and
 *    `EntitlementResolver` still computes the real state (grants, temporary passes, expiry);
 *  - Google Play Billing: `BillingEntitlementBridge`, the purchase ledger and the Play gateway keep
 *    working exactly as shipped, so a purchase in this build is simply redundant;
 *  - anything that reads the **resolved** state directly (`EntitlementResolver.resolve`) — unit tests
 *    can therefore still prove the Free-tier rules independently of this switch.
 *
 * To return to the normal Free/Freemium behaviour, set [FULL_PRO_UNLOCK] to `false` — one line,
 * nothing else.
 */
object InternalAccessPolicy {

    /** `true` only while shipping an owner/internal build with everything unlocked. */
    const val FULL_PRO_UNLOCK: Boolean = true

    /** Convenience read for UI copy ("Internal build — Pro active"). */
    val isEnabled: Boolean get() = FULL_PRO_UNLOCK
}

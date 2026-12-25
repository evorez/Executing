package `in`.evorez.executing.domain.entitlement

/**
 * P5 — single entitlement gate for the Focus engine's Premium surfaces.
 *
 * Nothing here invents its own truth: every check reads [EntitlementManager], which stays the only
 * Free/Premium authority in the app. Callers must treat a `false` result as "fall back to the Free
 * experience", never as an error — the Free tier keeps the Pomodoro/Countdown timer, the default
 * Deep Work profile and the session history.
 */
object FocusPremiumPolicy {

    /** Executing Pro is active for this session. */
    val isPro: Boolean get() = EntitlementManager.isPremium

    /**
     * Distraction Shield: real app blocking, intentional-open overlays and daily open limits.
     * Free users keep the timer and reminders only.
     */
    fun canUseDistractionShield(): Boolean = isPro

    /** Custom focus profiles (create/edit beyond the built-in catalog). */
    fun canCreateCustomProfiles(): Boolean = isPro

    /** Quick Settings "Executing Focus" tile. */
    fun canUseQuickTile(): Boolean = isPro

    // Honest upsell copy shared by the in-app dialog and the tile subtitle. No trial, no fake price,
    // no purchase flow: Play Billing is not wired in this build (see PremiumPlansScreen).
    const val UPSELL_TITLE: String = "Executing Pro"
    const val UPSELL_SHIELD: String =
        "The Distraction Shield blocks the apps you choose during Focus and shows the intentional-pause overlay. Available with Executing Pro."
    const val UPSELL_PROFILES: String =
        "Custom focus profiles (own icon, accent and blocked-app list) are part of Executing Pro. The built-in Deep Work profile stays free."
    const val UPSELL_TILE: String =
        "The Quick Settings focus tile is part of Executing Pro. You can always start a session from the Focus tab."
    const val UPSELL_DISMISS: String = "Keep using Free"
}

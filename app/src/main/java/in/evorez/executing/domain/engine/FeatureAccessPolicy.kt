package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.domain.model.AccessTier

/**
 * Complete Free vs Premium feature matrix (Sprint 1, section 13).
 *
 * Enforcement is intentionally *data driven*: [EntitlementFeatureConfig] decides whether a
 * premium classification is actually enforced. Production currently ships with enforcement
 * disabled for task limits, editions and widget customisation, because enabling it now would
 * introduce paywalls that the owner explicitly forbade in this sprint. The matrix exists so
 * that when the owner flips a flag, every surface (navigation, settings, deep links,
 * background services) answers the same question the same way.
 */
enum class ExecutingFeature(
    val isPremium: Boolean,
    val displayName: String
) {
    // ---- Always Free: losing access to these would lock users out of their own records ----
    CORE_HABIT_TRACKING(false, "Habit tracking"),
    TASKS_AND_CALENDAR(false, "Tasks & calendar"),
    BASIC_ROUTINES_AND_GOALS(false, "Routines & goals"),
    BASIC_FOCUS(false, "Focus timer"),
    BASIC_JOURNAL(false, "Journal"),
    ESSENTIAL_INSIGHTS(false, "Essential insights"),
    GOOGLE_SIGN_IN(false, "Google Sign-In"),
    DRIVE_BACKUP(false, "Google Drive backup"),
    ENCRYPTED_BACKUP_AND_RESTORE(false, "Encrypted backup & restore"),
    APP_LOCK(false, "App Lock"),
    PERSONAL_DATA_ACCESS(false, "Access to your own records"),
    PRIVACY_CONTROLS(false, "Privacy controls"),
    DATA_EXPORT(false, "Data export"),

    // ---- Premium classified (enforced only when the corresponding flag is enabled) ----
    ADVANCED_ANALYTICS(true, "Advanced analytics and reports"),
    SPECIAL_DESIGN_EDITIONS(true, "Premium design editions"),
    WIDGET_CUSTOMIZATION(true, "Widget customization"),
    UNLIMITED_ACTIVE_TASKS(true, "Unlimited active tasks");

    val isAlwaysFree: Boolean get() = !isPremium
}

/** Where a membership stands for a single feature, including the "discoverable but locked" case. */
enum class FeatureAccess {
    /** Fully usable. */
    ENABLED,

    /** Visible with a lock indicator; the underlying functionality stays inert. */
    LOCKED,

    /** Visible and browsable as a preview only — never functional. */
    PREVIEW_ONLY
}

object FeatureAccessPolicy {

    /**
     * Single decision point. Every caller that wants to gate a feature must ask this function,
     * so Free/Premium behaviour cannot drift between screens, deep links and workers.
     */
    fun accessFor(
        feature: ExecutingFeature,
        membership: MembershipSnapshot,
        config: EntitlementFeatureConfig = EntitlementFeatureConfig()
    ): FeatureAccess {
        if (feature.isAlwaysFree) return FeatureAccess.ENABLED
        val premiumActive = membership.isActive && membership.tier != AccessTier.FREE
        if (premiumActive) return FeatureAccess.ENABLED
        return when (feature) {
            ExecutingFeature.ADVANCED_ANALYTICS,
            ExecutingFeature.SPECIAL_DESIGN_EDITIONS,
            ExecutingFeature.WIDGET_CUSTOMIZATION,
            ExecutingFeature.UNLIMITED_ACTIVE_TASKS -> {
                if (isEnforced(feature, config)) FeatureAccess.LOCKED else FeatureAccess.ENABLED
            }
            else -> FeatureAccess.ENABLED
        }
    }

    fun isAvailable(
        feature: ExecutingFeature,
        membership: MembershipSnapshot,
        config: EntitlementFeatureConfig = EntitlementFeatureConfig()
    ): Boolean = accessFor(feature, membership, config) == FeatureAccess.ENABLED

    /** True when the owner has enabled enforcement of this premium classification. */
    fun isEnforced(
        feature: ExecutingFeature,
        config: EntitlementFeatureConfig = EntitlementFeatureConfig()
    ): Boolean = when (feature) {
        ExecutingFeature.UNLIMITED_ACTIVE_TASKS -> config.enforceTaskLimits
        ExecutingFeature.SPECIAL_DESIGN_EDITIONS -> config.enforceThemeLocks
        ExecutingFeature.WIDGET_CUSTOMIZATION -> config.enforceWidgetCustomizationLock
        // Analytics/reports have no enforcement flag yet: they stay open until the owner
        // classifies them, which is documented in the Free/Premium matrix.
        ExecutingFeature.ADVANCED_ANALYTICS -> false
        else -> false
    }

    /** Free-edition fallback used when Premium expires: never strips core functionality. */
    fun freeFallbackFeatures(): List<ExecutingFeature> = ExecutingFeature.entries.filter { it.isAlwaysFree }
}

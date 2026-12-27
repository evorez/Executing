package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Only two commercial tiers exist in Executing.
 * Performance preferences such as Lite Mode are never treated as commercial tiers.
 */
enum class CommercialTier(
    val displayName: String,
    val badgeLabel: String
) {
    EXECUTING_FREE(
        displayName = "Free",
        badgeLabel = "FREE"
    ),
    EXECUTING_PREMIUM(
        displayName = "Executing Premium",
        badgeLabel = "PREMIUM"
    )
}

/**
 * Internal pricing catalog configuration.
 * Consumer UI renders only the active catalog (`LAUNCH`) with no manual switch.
 */
enum class PricingScheduleMode(
    val title: String,
    val badgeLabel: String,
    val subtitle: String
) {
    LAUNCH(
        title = "Launch Offer",
        badgeLabel = "LAUNCH OFFER",
        subtitle = "Introductory pricing across all plans."
    ),
    PROPOSED_REGULAR(
        title = "Standard",
        badgeLabel = "STANDARD",
        subtitle = "Internal reference catalog."
    )
}

enum class PremiumPlanId(
    val displayName: String,
    val monthsCovered: Int?,
    val isRecurring: Boolean
) {
    MONTHLY(displayName = "Monthly", monthsCovered = 1, isRecurring = true),
    QUARTERLY(displayName = "Quarterly", monthsCovered = 3, isRecurring = true),
    YEARLY(displayName = "Yearly", monthsCovered = 12, isRecurring = true),
    LIFETIME(displayName = "Lifetime", monthsCovered = null, isRecurring = false);

    companion object {
        fun fromKey(raw: String?): PremiumPlanId {
            return when (raw?.trim()?.uppercase(Locale.US)) {
                "MONTHLY" -> MONTHLY
                "QUARTERLY" -> QUARTERLY
                "YEARLY", "ANNUAL" -> YEARLY
                "LIFETIME" -> LIFETIME
                else -> YEARLY
            }
        }
    }
}

data class MonthlyAlternativeOption(
    val id: String,
    val monthlyPriceInr: Int,
    val formattedPrice: String,
    val label: String,
    val note: String
)

data class LaunchComparisonDelta(
    val regularPriceInr: Int,
    val formattedRegularPrice: String,
    val differenceInr: Int,
    val percentBelowRegular: Int,
    val summary: String
)

data class PremiumPlanOption(
    val id: PremiumPlanId,
    val scheduleMode: PricingScheduleMode,
    val title: String,
    val tagline: String,
    val badge: String,
    val priceInr: Int,
    val heroPrice: String,
    val billingUnit: String,
    val billingCadenceLabel: String,
    val monthlyEquivalentInr: Double?,
    val formattedMonthlyEquivalent: String?,
    val savingsVsMonthlyPercent: Int,
    val savingsLabel: String?,
    val headlineSummary: String,
    val billingDetail: String,
    val isRecommended: Boolean = false,
    val isLifetime: Boolean = false,
    val launchComparison: LaunchComparisonDelta? = null,
    val strikethroughPrice: String? = null
)

data class LaunchOfferBannerModel(
    val eyebrow: String,
    val headline: String,
    val body: String,
    val monthlyAlternativeNote: String,
    val isPreviewOnly: Boolean = true
)

enum class ComparisonGroup(val title: String) {
    PRODUCTIVITY("Productivity"),
    APPEARANCE("Appearance"),
    INSIGHTS("Insights"),
    WIDGETS("Widgets"),
    PRIVACY_AND_SECURITY("Privacy & Security")
}

data class ProvisionalComparisonRow(
    val id: String,
    val featureTitle: String,
    val category: String,
    val group: ComparisonGroup,
    val freeValue: String,
    val premiumValue: String,
    val alwaysFreeGuarantee: Boolean = false,
    val isProvisionalPreview: Boolean = true
)

data class TemporaryAccessPresentation(
    val id: String,
    val title: String,
    val requiredStreakDays: Int,
    val milestoneRankName: String,
    val previewDurationLabel: String,
    val previewedEdition: AppEdition,
    val previewedFeatureLabel: String,
    val description: String,
    val availabilityNote: String,
    val isPreviewOnly: Boolean = true
)

data class FairnessPrinciple(
    val id: String,
    val title: String,
    val summary: String
)

data class EditionShowcaseItem(
    val edition: AppEdition,
    val title: String,
    val signatureTag: String,
    val description: String,
    val surfaceStyleLabel: String,
    val previewChecklist: List<String>
)

data class PremiumCapabilityShowcase(
    val id: String,
    val title: String,
    val subtitle: String,
    val highlightMetric: String,
    val details: List<String>,
    val previewKind: CapabilityPreviewKind
)

enum class CapabilityPreviewKind {
    EDITIONS,
    PERSONALIZATION,
    INSIGHTS,
    WIDGETS,
    HABIT_MANAGEMENT,
    STUDIO
}

data class PremiumFaqItem(
    val id: String,
    val question: String,
    val answer: String
)

/**
 * Isolated internal membership states preserved for future Play Billing integration
 * and automated tests. Consumer UI reads only live verified EntitlementState.
 */
enum class MembershipAccountState(
    val title: String,
    val badgeLabel: String,
    val tier: CommercialTier,
    val description: String
) {
    FREE(
        title = "Free",
        badgeLabel = "FREE",
        tier = CommercialTier.EXECUTING_FREE,
        description = "Core habit tracking, encrypted backup, App Lock, and earned achievements are active."
    ),
    LAUNCH_SUBSCRIPTION_ACTIVE(
        title = "Executing Premium (Launch)",
        badgeLabel = "LAUNCH",
        tier = CommercialTier.EXECUTING_PREMIUM,
        description = "Active Launch membership."
    ),
    MONTHLY_ACTIVE(
        title = "Executing Premium (Monthly)",
        badgeLabel = "MONTHLY",
        tier = CommercialTier.EXECUTING_PREMIUM,
        description = "Active monthly membership."
    ),
    QUARTERLY_ACTIVE(
        title = "Executing Premium (Quarterly)",
        badgeLabel = "QUARTERLY",
        tier = CommercialTier.EXECUTING_PREMIUM,
        description = "Active 3-month membership."
    ),
    YEARLY_ACTIVE(
        title = "Executing Premium (Yearly)",
        badgeLabel = "YEARLY",
        tier = CommercialTier.EXECUTING_PREMIUM,
        description = "Active annual membership."
    ),
    LIFETIME_ACTIVE(
        title = "Lifetime Member",
        badgeLabel = "LIFETIME",
        tier = CommercialTier.EXECUTING_PREMIUM,
        description = "Permanent one-time Executing Premium access."
    ),
    TEMPORARY_REWARD_PREVIEW_ACTIVE(
        title = "Lumina Discovery Pass",
        badgeLabel = "DISCOVERY",
        tier = CommercialTier.EXECUTING_FREE,
        description = "24-hour edition discovery earned from consistency milestones."
    ),
    GRACE_RENEWAL_ISSUE(
        title = "Renewal Attention Needed",
        badgeLabel = "GRACE",
        tier = CommercialTier.EXECUTING_PREMIUM,
        description = "Check your Google Play payment method to keep membership uninterrupted."
    ),
    EXPIRED(
        title = "Membership Ended",
        badgeLabel = "EXPIRED",
        tier = CommercialTier.EXECUTING_FREE,
        description = "Your data, backups, and core habits remain completely safe and accessible."
    ),
    BILLING_UNAVAILABLE(
        title = "Current plan: Free",
        badgeLabel = "FREE",
        tier = CommercialTier.EXECUTING_FREE,
        description = "Core tracking, encrypted backup, recovery, App Lock, and earned ranks remain active."
    )
}

/**
 * Isolated UI states for future Play Billing purchase & restore flows.
 * Not exposed in consumer navigation during pre-billing releases.
 */
enum class PurchaseFlowPreviewState(
    val label: String,
    val statusHeadline: String,
    val statusBody: String
) {
    IDLE(
        label = "Ready",
        statusHeadline = "Choose a plan",
        statusBody = "Select Monthly, Quarterly, Yearly, or Lifetime."
    ),
    LAUNCH_OFFER_AVAILABLE(
        label = "Launch Offer",
        statusHeadline = "Launch Offer",
        statusBody = "Introductory pricing starting from ₹66.58/month with Yearly."
    ),
    REGULAR_PRICING_PREVIEW(
        label = "Standard",
        statusHeadline = "Standard Pricing",
        statusBody = "Internal reference pricing catalog."
    ),
    PLAN_SELECTED(
        label = "Plan Selected",
        statusHeadline = "Plan Selected",
        statusBody = "Review your selected plan summary below."
    ),
    CHECKOUT_NOT_AVAILABLE(
        label = "Coming Soon",
        statusHeadline = "Purchases coming soon",
        statusBody = "In-app purchases are not yet available in this release."
    ),
    PROCESSING_PREVIEW(
        label = "Processing",
        statusHeadline = "Connecting to Google Play",
        statusBody = "Completing your purchase."
    ),
    PURCHASE_SUCCESS_PREVIEW(
        label = "Active",
        statusHeadline = "Welcome to Executing Premium",
        statusBody = "Your membership is now active."
    ),
    PURCHASE_CANCELLED_PREVIEW(
        label = "Cancelled",
        statusHeadline = "Purchase cancelled",
        statusBody = "No changes were made to your account."
    ),
    PURCHASE_FAILED_PREVIEW(
        label = "Failed",
        statusHeadline = "Purchase could not be completed",
        statusBody = "Please try again when ready."
    ),
    RESTORE_NOT_AVAILABLE(
        label = "Restore",
        statusHeadline = "Purchases coming soon",
        statusBody = "Purchase restoration will open once Google Play Billing launches."
    ),
    LIFETIME_OWNED_PREVIEW(
        label = "Lifetime",
        statusHeadline = "Lifetime Access Active",
        statusBody = "One-time access with no renewals."
    )
}

data class MembershipStatusSummary(
    val accountState: MembershipAccountState,
    val commercialTier: CommercialTier,
    val billingAvailable: Boolean,
    val statusHeadline: String,
    val statusDescription: String,
    val honestBillingNote: String
)

/**
 * Reusable trial-ready data contract kept inactive (`isEnabled = false`) until
 * real Google Play Billing offers are configured. Never fabricates trials or renewal dates.
 */
data class PremiumTrialOfferSpec(
    val isEnabled: Boolean = false,
    val badgeLabel: String = "",
    val headline: String = "",
    val postTrialPriceSummary: String = ""
) {
    companion object {
        val INACTIVE = PremiumTrialOfferSpec(isEnabled = false)
    }
}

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

object PremiumPlanCatalog {

    const val BRAND_TITLE = "EXECUTING PREMIUM"
    const val HERO_HEADLINE = "Discipline deserves more."
    const val HERO_SUBTITLE = "Make Executing truly yours."
    const val BRAND_ATTRIBUTION = "by Evorez Labs"

    val initialSuggestedPlanId: PremiumPlanId = PremiumPlanId.YEARLY
    val initialScheduleMode: PricingScheduleMode = PricingScheduleMode.LAUNCH
    val inactiveTrialOffer: PremiumTrialOfferSpec = PremiumTrialOfferSpec.INACTIVE

    /**
     * Internal-only configurable monthly alternative (₹199).
     * Never surfaced in consumer-facing UI.
     */
    val configurableMonthlyAlternative = MonthlyAlternativeOption(
        id = "monthly_alt_199",
        monthlyPriceInr = 199,
        formattedPrice = "₹199",
        label = "Internal Monthly Alternative",
        note = "Internal ₹199 monthly pricing option."
    )

    val launchOfferBanner = LaunchOfferBannerModel(
        eyebrow = "LAUNCH OFFER",
        headline = "Launch Offer",
        body = "Start from ₹66.58/month with Yearly, or choose one-time Lifetime access with no renewals.",
        monthlyAlternativeNote = ""
    )

    val defaultTemporaryRewardPreview = TemporaryAccessPresentation(
        id = "initiate_lumina_24h_preview",
        title = "Earn 24h Lumina Discovery",
        requiredStreakDays = 7,
        milestoneRankName = "Initiate",
        previewDurationLabel = "24h Lumina",
        previewedEdition = AppEdition.LUMINA,
        previewedFeatureLabel = "Lumina Edition",
        description = "Reach 7 consecutive execution days to unlock the Initiate badge and experience Lumina Edition for 24 hours.",
        availabilityNote = "Automated streak rewards will open in an upcoming update."
    )

    val fairnessPrinciples: List<FairnessPrinciple> = listOf(
        FairnessPrinciple(
            id = "no_paid_xp",
            title = "Scores & streaks stay real",
            summary = "Consistent days and scores reflect genuine execution — never paid boosts or streak freezes."
        ),
        FairnessPrinciple(
            id = "no_paid_ranks",
            title = "Discipline ranks are strictly earned",
            summary = "Initiate through Legendary badges can never be purchased."
        ),
        FairnessPrinciple(
            id = "no_leaderboard_boost",
            title = "Zero competitive advantages",
            summary = "Membership personalizes your workspace without altering execution math."
        ),
        FairnessPrinciple(
            id = "distinct_emblem",
            title = "Distinct membership emblem",
            summary = "Premium and Lifetime crests use their own obsidian-and-gold identity, separate from earned ranks."
        )
    )

    val editionShowcases: List<EditionShowcaseItem> = listOf(
        EditionShowcaseItem(
            edition = AppEdition.CLASSIC,
            title = "Classic",
            signatureTag = "CLASSIC",
            description = "Clean surfaces, high legibility, and balanced editorial spacing.",
            surfaceStyleLabel = "Minimal Precision",
            previewChecklist = listOf("Structured daily cards & hairline framing", "Light, Dark & AMOLED support")
        ),
        EditionShowcaseItem(
            edition = AppEdition.VERTEX,
            title = "Vertex",
            signatureTag = "VERTEX",
            description = "Sharp geometric alignment, lime telemetry, and structured sprint focus.",
            surfaceStyleLabel = "Geometric Carbon",
            previewChecklist = listOf("Precision angle framing & crisp gauges", "Built for structured daily sprints")
        ),
        EditionShowcaseItem(
            edition = AppEdition.NEON,
            title = "Neon",
            signatureTag = "NEON",
            description = "Deep nightscape with cyan and magenta luminous energy rails.",
            surfaceStyleLabel = "Obsidian Synth",
            previewChecklist = listOf("High-contrast dark surfaces", "Expressive momentum accents")
        ),
        EditionShowcaseItem(
            edition = AppEdition.LUMINA,
            title = "Lumina",
            signatureTag = "LUMINA",
            description = "Translucent luminous layers with warm violet-to-peach depth.",
            surfaceStyleLabel = "Luminous Glass",
            previewChecklist = listOf("Soft diffused depth & calm focus rings", "Designed for unhurried daily flow")
        ),
        EditionShowcaseItem(
            edition = AppEdition.MOCHI,
            title = "Mochi",
            signatureTag = "MOCHI",
            description = "Rounded, cushioned surfaces with approachable tactile warmth.",
            surfaceStyleLabel = "Soft Tactile",
            previewChecklist = listOf("Sculpted clay-like cards & gentle motion", "Warm everyday habit rhythm")
        ),
        EditionShowcaseItem(
            edition = AppEdition.AURA,
            title = "Aura",
            signatureTag = "AURA",
            description = "Serene, quiet editorial layout crafted for distraction-free focus.",
            surfaceStyleLabel = "Quiet Editorial",
            previewChecklist = listOf("Airy typographic hierarchy", "Calm contrast without clutter")
        )
    )

    /**
     * Consumer-facing benefit showcase carousel items (Section 4).
     */
    val capabilityShowcases: List<PremiumCapabilityShowcase> = listOf(
        PremiumCapabilityShowcase(
            id = "cap_editions",
            title = "Six unique editions",
            subtitle = "Transform your entire workspace across Classic, Vertex, Neon, Lumina, Mochi, and Aura.",
            highlightMetric = "6 Editions",
            details = listOf(
                "Adapts Home, Tasks, Planner, Stats, and Quick Log",
                "Tap any edition below for a live visual preview"
            ),
            previewKind = CapabilityPreviewKind.EDITIONS
        ),
        PremiumCapabilityShowcase(
            id = "cap_personalization",
            title = "Make every detail yours",
            subtitle = "Customize accent palettes, typography, glass depth, Light, Dark, and pure AMOLED.",
            highlightMetric = "Full Studio",
            details = listOf(
                "Per-edition color accents with automatic contrast protection",
                "Honors Reduced Motion and Lite Mode preferences"
            ),
            previewKind = CapabilityPreviewKind.PERSONALIZATION
        ),
        PremiumCapabilityShowcase(
            id = "cap_insights",
            title = "Discover deeper insights",
            subtitle = "Explore 365-day habit heatmaps, execution scores, and daily-to-yearly reviews.",
            highlightMetric = "Deep Insights",
            details = listOf(
                "Weighted execution score trends and consistency heatmaps",
                "Mood, sleep, and Focus session telemetry"
            ),
            previewKind = CapabilityPreviewKind.INSIGHTS
        ),
        PremiumCapabilityShowcase(
            id = "cap_widgets",
            title = "Personalize your widgets",
            subtitle = "30 interactive launcher and board widgets for timelines, hydration, streaks, and Focus.",
            highlightMetric = "30 Widgets",
            details = listOf(
                "Customizable board layout and launcher widget presets",
                "Backed by private, encrypted local storage"
            ),
            previewKind = CapabilityPreviewKind.WIDGETS
        ),
        PremiumCapabilityShowcase(
            id = "cap_habits",
            title = "Build without limits",
            subtitle = "Track unlimited habits, routines, goals, and linked health or focus targets.",
            highlightMetric = "Unlimited",
            details = listOf(
                "Core habit tracking, routines, and Focus stay free for everyone",
                "Precision fractional and continuous target logging"
            ),
            previewKind = CapabilityPreviewKind.HABIT_MANAGEMENT
        )
    )

    val comparisonRows: List<ProvisionalComparisonRow> = listOf(
        ProvisionalComparisonRow(
            id = "cmp_core",
            featureTitle = "Unlimited habits, tasks, routines & Focus",
            category = "Productivity",
            group = ComparisonGroup.PRODUCTIVITY,
            freeValue = "Included",
            premiumValue = "Included",
            alwaysFreeGuarantee = true,
            isProvisionalPreview = false
        ),
        ProvisionalComparisonRow(
            id = "cmp_goals",
            featureTitle = "Goals, linked trackers & custom schedules",
            category = "Productivity",
            group = ComparisonGroup.PRODUCTIVITY,
            freeValue = "Included",
            premiumValue = "Included",
            alwaysFreeGuarantee = true,
            isProvisionalPreview = false
        ),
        ProvisionalComparisonRow(
            id = "cmp_editions",
            featureTitle = "All 6 signature design editions (Classic to Aura)",
            category = "Appearance",
            group = ComparisonGroup.APPEARANCE,
            freeValue = "Early access",
            premiumValue = "All 6 Editions",
            alwaysFreeGuarantee = false,
            isProvisionalPreview = true
        ),
        ProvisionalComparisonRow(
            id = "cmp_studio",
            featureTitle = "Appearance Studio, accents & typography",
            category = "Appearance",
            group = ComparisonGroup.APPEARANCE,
            freeValue = "Early access",
            premiumValue = "Full Studio",
            alwaysFreeGuarantee = false,
            isProvisionalPreview = true
        ),
        ProvisionalComparisonRow(
            id = "cmp_insights",
            featureTitle = "365-day heatmaps, trends & period reviews",
            category = "Insights",
            group = ComparisonGroup.INSIGHTS,
            freeValue = "Early access",
            premiumValue = "Full Insights",
            alwaysFreeGuarantee = false,
            isProvisionalPreview = true
        ),
        ProvisionalComparisonRow(
            id = "cmp_widgets",
            featureTitle = "30 launcher & board widgets + custom presets",
            category = "Widgets",
            group = ComparisonGroup.WIDGETS,
            freeValue = "Early access",
            premiumValue = "All 30 Widgets",
            alwaysFreeGuarantee = false,
            isProvisionalPreview = true
        ),
        ProvisionalComparisonRow(
            id = "cmp_security",
            featureTitle = "App Lock, encrypted backup & recovery",
            category = "Privacy & Security",
            group = ComparisonGroup.PRIVACY_AND_SECURITY,
            freeValue = "Always Free",
            premiumValue = "Always Free",
            alwaysFreeGuarantee = true,
            isProvisionalPreview = false
        ),
        ProvisionalComparisonRow(
            id = "cmp_ranks",
            featureTitle = "Earned Discipline Ranks & streak integrity",
            category = "Privacy & Security",
            group = ComparisonGroup.PRIVACY_AND_SECURITY,
            freeValue = "Earned Only",
            premiumValue = "Earned Only",
            alwaysFreeGuarantee = true,
            isProvisionalPreview = false
        )
    )

    val faqItems: List<PremiumFaqItem> = listOf(
        PremiumFaqItem(
            id = "faq_free",
            question = "What stays free in Executing?",
            answer = "Core habit and task tracking, Focus timer, App Lock, encrypted local backup and recovery, and earned discipline ranks stay free."
        ),
        PremiumFaqItem(
            id = "faq_billing",
            question = "Can I purchase Executing Premium right now?",
            answer = "Purchases are coming soon. In this release, you can explore all plans, editions, and upcoming features freely without being charged."
        ),
        PremiumFaqItem(
            id = "faq_lifetime",
            question = "How does Lifetime work?",
            answer = "Lifetime is a single one-time payment with no recurring renewals. Discipline ranks and streaks always remain earned through real daily execution."
        ),
        PremiumFaqItem(
            id = "faq_privacy",
            question = "Does Executing stay private and ad-free?",
            answer = "Yes. Executing is local-first with encrypted on-device storage and encrypted backups."
        )
    )

    private val launchPricesInr = mapOf(
        PremiumPlanId.MONTHLY to 99,
        PremiumPlanId.QUARTERLY to 249,
        PremiumPlanId.YEARLY to 799,
        PremiumPlanId.LIFETIME to 1499
    )

    private val proposedRegularPricesInr = mapOf(
        PremiumPlanId.MONTHLY to 149,
        PremiumPlanId.QUARTERLY to 299,
        PremiumPlanId.YEARLY to 899,
        PremiumPlanId.LIFETIME to 1599
    )

    /**
     * Consumer-facing active pricing catalog (`LAUNCH`).
     * Does not expose hypothetical future prices or comparison deltas.
     */
    fun plansFor(mode: PricingScheduleMode = PricingScheduleMode.LAUNCH): List<PremiumPlanOption> {
        val priceMap = when (mode) {
            PricingScheduleMode.LAUNCH -> launchPricesInr
            PricingScheduleMode.PROPOSED_REGULAR -> proposedRegularPricesInr
        }
        val monthlyBase = priceMap.getValue(PremiumPlanId.MONTHLY)

        return listOf(
            buildOption(
                id = PremiumPlanId.MONTHLY,
                mode = mode,
                priceInr = priceMap.getValue(PremiumPlanId.MONTHLY),
                monthlyBaseInr = monthlyBase
            ),
            buildOption(
                id = PremiumPlanId.QUARTERLY,
                mode = mode,
                priceInr = priceMap.getValue(PremiumPlanId.QUARTERLY),
                monthlyBaseInr = monthlyBase
            ),
            buildOption(
                id = PremiumPlanId.YEARLY,
                mode = mode,
                priceInr = priceMap.getValue(PremiumPlanId.YEARLY),
                monthlyBaseInr = monthlyBase
            ),
            buildOption(
                id = PremiumPlanId.LIFETIME,
                mode = mode,
                priceInr = priceMap.getValue(PremiumPlanId.LIFETIME),
                monthlyBaseInr = monthlyBase
            )
        )
    }

    val plans: List<PremiumPlanOption>
        get() = plansFor(PricingScheduleMode.LAUNCH)

    /**
     * Internal regular pricing configuration preserved for future transitions and unit tests.
     */
    val proposedRegularPlans: List<PremiumPlanOption>
        get() = plansFor(PricingScheduleMode.PROPOSED_REGULAR)

    fun byId(
        id: PremiumPlanId,
        mode: PricingScheduleMode = PricingScheduleMode.LAUNCH
    ): PremiumPlanOption = plansFor(mode).first { it.id == id }

    fun compactSummaryText(mode: PricingScheduleMode = PricingScheduleMode.LAUNCH): String {
        val yearly = byId(PremiumPlanId.YEARLY, mode)
        val eq = yearly.formattedMonthlyEquivalent ?: "${yearly.heroPrice}/year"
        return if (mode == PricingScheduleMode.LAUNCH) {
            "From $eq · Launch offer"
        } else {
            "From $eq"
        }
    }

    fun compactMonthlyBadgeText(mode: PricingScheduleMode = PricingScheduleMode.LAUNCH): String {
        val yearly = byId(PremiumPlanId.YEARLY, mode)
        val monthlyEq = yearly.formattedMonthlyEquivalent?.replace("/month", "/mo") ?: "${yearly.heroPrice}/yr"
        return "From $monthlyEq"
    }

    /**
     * Resolves genuine current membership state strictly from verified EntitlementState
     * without fabricating billing history, renewal dates, or unverified entitlements.
     */
    fun resolveMembershipSummary(
        entitlementState: EntitlementState,
        billingAvailable: Boolean = false
    ): MembershipStatusSummary {
        if (!entitlementState.hasTrustedEntitlementAuthority || entitlementState.effectiveTier == AccessTier.FREE) {
            val state = if (!billingAvailable) {
                MembershipAccountState.BILLING_UNAVAILABLE
            } else {
                MembershipAccountState.FREE
            }
            return MembershipStatusSummary(
                accountState = state,
                commercialTier = CommercialTier.EXECUTING_FREE,
                billingAvailable = billingAvailable,
                statusHeadline = "Current plan: Free",
                statusDescription = "Core tracking, encrypted backup, recovery, App Lock, and earned achievements are active.",
                honestBillingNote = if (billingAvailable) {
                    "No active subscription."
                } else {
                    "Premium: Coming soon"
                }
            )
        }

        val state = if (entitlementState.isLifetime) {
            MembershipAccountState.LIFETIME_ACTIVE
        } else {
            MembershipAccountState.YEARLY_ACTIVE
        }
        return MembershipStatusSummary(
            accountState = state,
            commercialTier = CommercialTier.EXECUTING_PREMIUM,
            billingAvailable = billingAvailable,
            statusHeadline = state.title,
            statusDescription = "Executing Premium is active on your account.",
            honestBillingNote = if (entitlementState.isLifetime) {
                "One-time Lifetime access."
            } else {
                "Managed via Google Play."
            }
        )
    }

    val includedFeatures: List<Pair<String, String>> = listOf(
        "Six unique editions" to "Classic, Vertex, Neon, Lumina, Mochi & Aura",
        "Personalize your widgets" to "30 interactive home-screen and board widgets",
        "Discover deeper insights" to "Heatmaps, scores & period reviews",
        "Make every detail yours" to "Accent palettes, glass depth & typography"
    )

    fun formatInr(amount: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        return "₹${formatter.format(amount)}"
    }

    fun formatMonthlyEquivalent(totalInr: Int, months: Int): String {
        val exact = totalInr.toDouble() / months.toDouble()
        val roundedTwoDecimals = (exact * 100.0).roundToInt() / 100.0
        val whole = roundedTwoDecimals.toInt()
        return if (kotlin.math.abs(roundedTwoDecimals - whole) < 0.005) {
            "₹$whole/month"
        } else {
            val formatted = String.format(Locale.US, "%.2f", roundedTwoDecimals)
            "₹$formatted/month"
        }
    }

    fun computeSavingsPercent(planPriceInr: Int, months: Int, monthlyPriceInr: Int): Int {
        if (months <= 1 || monthlyPriceInr <= 0) return 0
        val baseline = months * monthlyPriceInr
        if (planPriceInr >= baseline) return 0
        val pct = ((baseline - planPriceInr).toDouble() / baseline.toDouble()) * 100.0
        return pct.roundToInt().coerceIn(0, 99)
    }

    private fun buildOption(
        id: PremiumPlanId,
        mode: PricingScheduleMode,
        priceInr: Int,
        monthlyBaseInr: Int
    ): PremiumPlanOption {
        val heroPrice = formatInr(priceInr)
        val months = id.monthsCovered
        val monthlyEq = months?.let { priceInr.toDouble() / it.toDouble() }
        val formattedEq = months?.let { formatMonthlyEquivalent(priceInr, it) }
        val savings = months?.let { computeSavingsPercent(priceInr, it, monthlyBaseInr) } ?: 0

        return when (id) {
            PremiumPlanId.MONTHLY -> PremiumPlanOption(
                id = id,
                scheduleMode = mode,
                title = "Monthly",
                tagline = "Flexible monthly access",
                badge = "",
                priceInr = priceInr,
                heroPrice = heroPrice,
                billingUnit = "Per month",
                billingCadenceLabel = "Billed monthly",
                monthlyEquivalentInr = monthlyEq,
                formattedMonthlyEquivalent = formattedEq,
                savingsVsMonthlyPercent = 0,
                savingsLabel = null,
                headlineSummary = "$heroPrice per month.",
                billingDetail = "Per month",
                isRecommended = false,
                isLifetime = false,
                launchComparison = null
            )

            PremiumPlanId.QUARTERLY -> PremiumPlanOption(
                id = id,
                scheduleMode = mode,
                title = "Quarterly",
                tagline = "3-month commitment",
                badge = "",
                priceInr = priceInr,
                heroPrice = heroPrice,
                billingUnit = "Every 3 months",
                billingCadenceLabel = "Billed every 3 months",
                monthlyEquivalentInr = monthlyEq,
                formattedMonthlyEquivalent = formattedEq,
                savingsVsMonthlyPercent = savings,
                savingsLabel = if (savings > 0) "Save $savings% vs monthly" else null,
                headlineSummary = "$heroPrice every 3 months ($formattedEq · Save $savings% vs monthly).",
                billingDetail = "${formattedEq ?: heroPrice} · Save $savings% vs monthly",
                isRecommended = false,
                isLifetime = false,
                launchComparison = null
            )

            PremiumPlanId.YEARLY -> PremiumPlanOption(
                id = id,
                scheduleMode = mode,
                title = "Yearly",
                tagline = "Full-year access",
                badge = "BEST VALUE",
                priceInr = priceInr,
                heroPrice = heroPrice,
                billingUnit = "Per year",
                billingCadenceLabel = "Billed yearly",
                monthlyEquivalentInr = monthlyEq,
                formattedMonthlyEquivalent = formattedEq,
                savingsVsMonthlyPercent = savings,
                savingsLabel = if (savings > 0) "Save $savings% vs monthly" else null,
                headlineSummary = "$heroPrice per year ($formattedEq · Save $savings% vs monthly).",
                billingDetail = "${formattedEq ?: heroPrice} · Save $savings% vs monthly",
                isRecommended = true,
                isLifetime = false,
                launchComparison = null
            )

            PremiumPlanId.LIFETIME -> PremiumPlanOption(
                id = id,
                scheduleMode = mode,
                title = "Lifetime",
                tagline = "Yours to keep.",
                badge = "LIFETIME",
                priceInr = priceInr,
                heroPrice = heroPrice,
                billingUnit = "One-time",
                billingCadenceLabel = "One-time payment",
                monthlyEquivalentInr = null,
                formattedMonthlyEquivalent = null,
                savingsVsMonthlyPercent = 0,
                savingsLabel = "No renewals",
                headlineSummary = "$heroPrice one-time payment. No renewals.",
                billingDetail = "No renewals · Yours to keep.",
                isRecommended = false,
                isLifetime = true,
                launchComparison = null
            )
        }
    }
}

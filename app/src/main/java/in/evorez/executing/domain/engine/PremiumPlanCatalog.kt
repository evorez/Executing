package `in`.evorez.executing.domain.engine

enum class PremiumPlanId {
    MONTHLY,
    ANNUAL,
    LIFETIME
}

data class PremiumPlanOption(
    val id: PremiumPlanId,
    val title: String,
    val badge: String,
    val heroPrice: String,
    val billingUnit: String,
    val strikethroughPrice: String?,
    val headlineSummary: String,
    val billingDetail: String,
    val isRecommended: Boolean = false
)

object PremiumPlanCatalog {
    val plans: List<PremiumPlanOption> = listOf(
        PremiumPlanOption(
            id = PremiumPlanId.MONTHLY,
            title = "Monthly",
            badge = "50% OFF",
            heroPrice = "₹49",
            billingUnit = "first month",
            strikethroughPrice = "₹99",
            headlineSummary = "₹49 for the first month (50% OFF), then ₹99/month.",
            billingDetail = "First month ₹49 · Renews at ₹99/month · Cancel anytime"
        ),
        PremiumPlanOption(
            id = PremiumPlanId.ANNUAL,
            title = "Annual",
            badge = "58% SAVINGS",
            heroPrice = "₹499",
            billingUnit = "/ year",
            strikethroughPrice = "₹1,188",
            headlineSummary = "₹499/year (₹41.58/month equivalent, 58% savings).",
            billingDetail = "Billed ₹499/year · ₹41.58/month equivalent · Renews yearly",
            isRecommended = true
        ),
        PremiumPlanOption(
            id = PremiumPlanId.LIFETIME,
            title = "Lifetime",
            badge = "ONE-TIME",
            heroPrice = "₹799",
            billingUnit = "one-time",
            strikethroughPrice = null,
            headlineSummary = "₹799 one-time payment.",
            billingDetail = "Pay ₹799 once · Permanent access · No renewals"
        )
    )

    val includedFeatures: List<Pair<String, String>> = listOf(
        "All 8 Design Editions" to "Classic, Iron Realm, Vanguard, Aura, Lumina, Vertex, Mochi & Neon",
        "25+ Widgets" to "Interactive dashboard widgets & timelines",
        "Google Drive Cloud Sync" to "Encrypted cloud backup & device restore",
        "Unlimited Execution System" to "Unlimited habits, time blocks, focus, trackers & insights"
    )

    fun byId(id: PremiumPlanId): PremiumPlanOption =
        plans.first { it.id == id }
}

package com.evorez.executing.domain.engine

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
            badge = "50.5% OFF",
            heroPrice = "₹49",
            billingUnit = "first month",
            strikethroughPrice = "₹99",
            headlineSummary = "₹49 for the first month (50.5% OFF), then ₹99/month.",
            billingDetail = "First month ₹49 · Renowned flexibility, then ₹99/month · Cancel anytime"
        ),
        PremiumPlanOption(
            id = PremiumPlanId.ANNUAL,
            title = "Annual",
            badge = "74.8% SAVINGS",
            heroPrice = "₹299",
            billingUnit = "/ year",
            strikethroughPrice = "₹1,188",
            headlineSummary = "₹299/year (equivalent to ₹24.92/month, 74.8% savings).",
            billingDetail = "Billed ₹299/year · Equivalent to ₹24.92/month · Best value",
            isRecommended = true
        ),
        PremiumPlanOption(
            id = PremiumPlanId.LIFETIME,
            title = "Lifetime",
            badge = "ONE-TIME",
            heroPrice = "₹499",
            billingUnit = "one-time",
            strikethroughPrice = null,
            headlineSummary = "₹499 one-time payment.",
            billingDetail = "Pay ₹499 once · Unlock Full Premium forever with zero renewals"
        )
    )

    val includedFeatures: List<Pair<String, String>> = listOf(
        "All 6 Design Editions" to "Classic, Aura, Lumina, Vertex, Mochi & Neon with full glass optics",
        "26 Universal Interactive Widgets" to "2D drag-and-drop dashboard + Multi-Day & Hourly Capsule timelines",
        "Google Drive Cloud Sync" to "Encrypted JSON cloud backup & instant cross-device restore",
        "Unlimited Execution System" to "Unlimited habits, time blocks, focus sessions, trackers & insights"
    )

    fun byId(id: PremiumPlanId): PremiumPlanOption =
        plans.first { it.id == id }
}

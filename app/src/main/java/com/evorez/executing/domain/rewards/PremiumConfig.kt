package com.evorez.executing.domain.rewards

/**
 * Single authoritative configuration for EXECUTING Pet & Rewards Premium (v1).
 * Keeps all premium unlocks, reward grant durations, and species gating in one place
 * without coupling any payment SDK.
 */
object PremiumConfig {
    const val V1_GOLDEN_AURA_ID = "GOLDEN_AURA"
    const val V1_EXCLUSIVE_ACCESSORY_ID = "STARLIGHT_CROWN"
    const val V1_SPECIAL_EFFECT_ID = "STARFALL_TRAIL"

    val v1Unlocks: List<PremiumUnlockDefinition> = listOf(
        PremiumUnlockDefinition(
            id = V1_GOLDEN_AURA_ID,
            title = "Golden Aura",
            description = "Radiant warm gold halo ring behind your companion"
        ),
        PremiumUnlockDefinition(
            id = V1_EXCLUSIVE_ACCESSORY_ID,
            title = "Starlight Crown",
            description = "Exclusive crystalline crest accessory"
        ),
        PremiumUnlockDefinition(
            id = V1_SPECIAL_EFFECT_ID,
            title = "Starfall Trail",
            description = "Luminous diamond motes drifting around the pedestal"
        )
    )

    val badgePremiumGrantDays: Map<Int, Int> = mapOf(
        30 to 7,
        90 to 14
    )

    val premiumSpeciesIds: Set<PetSpeciesId> = setOf(
        PetSpeciesId.KITSUNE,
        PetSpeciesId.PHOENIX,
        PetSpeciesId.DRAGON,
        PetSpeciesId.WOLF,
        PetSpeciesId.PANDA
    )
}

data class PremiumUnlockDefinition(
    val id: String,
    val title: String,
    val description: String
)

data class PremiumEntitlement(
    val isActive: Boolean,
    val expiresAtEpochDay: Long?,
    val daysRemaining: Int,
    val activeUnlockIds: Set<String>
)

/**
 * Single interface behind which premium status and expiry live.
 * Future billing providers can wrap or implement this without touching UI/domain logic.
 */
interface PremiumEntitlementProvider {
    fun resolveEntitlement(
        premiumExpiresAtEpochDay: Long?,
        effectiveTodayEpochDay: Long
    ): PremiumEntitlement
}

object DefaultPremiumEntitlementProvider : PremiumEntitlementProvider {
    override fun resolveEntitlement(
        premiumExpiresAtEpochDay: Long?,
        effectiveTodayEpochDay: Long
    ): PremiumEntitlement {
        val active = premiumExpiresAtEpochDay != null && effectiveTodayEpochDay < premiumExpiresAtEpochDay
        val remaining = if (active && premiumExpiresAtEpochDay != null) {
            (premiumExpiresAtEpochDay - effectiveTodayEpochDay).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val unlocks = if (active) {
            setOf(
                PremiumConfig.V1_GOLDEN_AURA_ID,
                PremiumConfig.V1_EXCLUSIVE_ACCESSORY_ID,
                PremiumConfig.V1_SPECIAL_EFFECT_ID
            )
        } else {
            emptySet()
        }
        return PremiumEntitlement(
            isActive = active,
            expiresAtEpochDay = premiumExpiresAtEpochDay,
            daysRemaining = remaining,
            activeUnlockIds = unlocks
        )
    }
}

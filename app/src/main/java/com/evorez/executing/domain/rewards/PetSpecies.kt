package com.evorez.executing.domain.rewards

import kotlinx.serialization.Serializable

@Serializable
enum class PetSpeciesId {
    CAT,
    KITSUNE,
    PHOENIX,
    DRAGON,
    WOLF,
    PANDA
}

@Serializable
enum class PetStage(
    val index: Int,
    val label: String,
    val minBestStreak: Int,
    val maxBestStreakInclusive: Int?
) {
    BABY(0, "Baby", 0, 6),
    YOUNG(1, "Young", 7, 29),
    ELITE(2, "Elite", 30, 89),
    LEGENDARY(3, "Legendary", 90, null);

    companion object {
        fun fromBestStreak(bestStreak: Int): PetStage {
            val safe = bestStreak.coerceAtLeast(0)
            return when {
                safe >= 90 -> LEGENDARY
                safe >= 30 -> ELITE
                safe >= 7 -> YOUNG
                else -> BABY
            }
        }
    }
}

@Serializable
enum class PetAccessoryId(
    val title: String,
    val unlockDay: Int,
    val isPremiumExclusive: Boolean = false
) {
    TOY_BALL("Toy Ball", 3),
    BELL("Golden Bell", 14),
    SCARF("Cozy Scarf", 60),
    GOLDEN_COLLAR("Golden Collar", 180),
    HALO("Celestial Halo", 365),
    STARLIGHT_CROWN("Starlight Crown", 0, isPremiumExclusive = true)
}

data class PetCoatPalette(
    val highlightHex: Long,
    val midtoneHex: Long,
    val shadowHex: Long,
    val creamHex: Long,
    val stripeHex: Long,
    val noseHex: Long,
    val irisTopHex: Long,
    val irisBottomHex: Long
)

data class PetStageSpec(
    val stage: PetStage,
    val title: String,
    val moodLabel: String,
    val silhouetteScale: Float,
    val headScale: Float,
    val earHeightScale: Float,
    val tailLengthScale: Float
)

data class PetSpeciesSpec(
    val id: PetSpeciesId,
    val displayName: String,
    val defaultPetName: String,
    val themeTag: String,
    val isFree: Boolean,
    val isImplemented: Boolean,
    val stages: List<PetStageSpec>,
    val coat: PetCoatPalette
)

/**
 * Species defined purely as data so adding Kitsune, Phoenix, Dragon, Wolf, and Panda
 * requires zero changes to stage thresholds, unlock rules, or persistence.
 */
object PetCatalog {
    val allSpecies: List<PetSpeciesSpec> = listOf(
        PetSpeciesSpec(
            id = PetSpeciesId.CAT,
            displayName = "Ginger Tabby Cat",
            defaultPetName = "Ginger",
            themeTag = "Steadfast Companion",
            isFree = true,
            isImplemented = true,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Kitten", "Curious & Wobbly", 0.78f, 1.12f, 0.86f, 0.55f),
                PetStageSpec(PetStage.YOUNG, "Young Cat", "Playful & Alert", 0.90f, 1.02f, 0.96f, 0.82f),
                PetStageSpec(PetStage.ELITE, "Elite Cat", "Sleek & Focused", 0.98f, 0.96f, 1.04f, 0.96f),
                PetStageSpec(PetStage.LEGENDARY, "Ascendant Cat", "Majestic Guardian", 1.04f, 0.95f, 1.10f, 1.12f)
            ),
            coat = PetCoatPalette(
                highlightHex = 0xFFF7BE7C,
                midtoneHex = 0xFFF2A154,
                shadowHex = 0xFFB65B1B,
                creamHex = 0xFFFFE9CB,
                stripeHex = 0xFFB45616,
                noseHex = 0xFFE9727A,
                irisTopHex = 0xFFE08A14,
                irisBottomHex = 0xFFFFD24C
            )
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.KITSUNE,
            displayName = "Kitsune",
            defaultPetName = "Kitsune",
            themeTag = "Mystic Fox · 1 → 9 Tails",
            isFree = false,
            isImplemented = false,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "1-Tail Kit", "Coming soon", 0.8f, 1.1f, 1.0f, 0.8f),
                PetStageSpec(PetStage.YOUNG, "3-Tail Fox", "Coming soon", 0.9f, 1.0f, 1.0f, 0.95f),
                PetStageSpec(PetStage.ELITE, "5-Tail Mystic", "Coming soon", 1.0f, 0.96f, 1.05f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "9-Tail Kitsune", "Coming soon", 1.05f, 0.95f, 1.1f, 1.2f)
            ),
            coat = PetCoatPalette(0xFFFFF5EB, 0xFFF48C64, 0xFFB5432A, 0xFFFFFBF7, 0xFFE11D48, 0xFFFB7185, 0xFF7C3AED, 0xFF38BDF8)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.PHOENIX,
            displayName = "Phoenix",
            defaultPetName = "Solis",
            themeTag = "Comeback Firebird",
            isFree = false,
            isImplemented = false,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Ember Chick", "Coming soon", 0.8f, 1.1f, 0.9f, 0.7f),
                PetStageSpec(PetStage.YOUNG, "Fledgling", "Coming soon", 0.9f, 1.0f, 0.95f, 0.9f),
                PetStageSpec(PetStage.ELITE, "Phoenix", "Coming soon", 1.0f, 0.96f, 1.0f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "Solar Phoenix", "Coming soon", 1.05f, 0.95f, 1.05f, 1.2f)
            ),
            coat = PetCoatPalette(0xFFFFE57F, 0xFFFF7A2F, 0xFFB91C1C, 0xFFFFF8E1, 0xFFF59E0B, 0xFFFB923C, 0xFFFEF08A, 0xFFF97316)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.DRAGON,
            displayName = "Dragon",
            defaultPetName = "Draco",
            themeTag = "Power & Mastery",
            isFree = false,
            isImplemented = false,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Hatchling", "Coming soon", 0.8f, 1.1f, 0.9f, 0.75f),
                PetStageSpec(PetStage.YOUNG, "Drake", "Coming soon", 0.9f, 1.0f, 0.95f, 0.9f),
                PetStageSpec(PetStage.ELITE, "Winged Dragon", "Coming soon", 1.0f, 0.96f, 1.0f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "Elder Dragon", "Coming soon", 1.06f, 0.95f, 1.05f, 1.2f)
            ),
            coat = PetCoatPalette(0xFF6EE7B7, 0xFF10B981, 0xFF065F46, 0xFFD1FAE5, 0xFF047857, 0xFF34D399, 0xFFFBBF24, 0xFFFEF08A)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.WOLF,
            displayName = "Wolf",
            defaultPetName = "Lupa",
            themeTag = "Steadfast Discipline",
            isFree = false,
            isImplemented = false,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Pup", "Coming soon", 0.8f, 1.1f, 0.9f, 0.7f),
                PetStageSpec(PetStage.YOUNG, "Young Wolf", "Coming soon", 0.9f, 1.0f, 0.95f, 0.9f),
                PetStageSpec(PetStage.ELITE, "Alpha", "Coming soon", 1.0f, 0.96f, 1.02f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "Moon Wolf", "Coming soon", 1.05f, 0.95f, 1.08f, 1.15f)
            ),
            coat = PetCoatPalette(0xFFE2E8F0, 0xFF94A3B8, 0xFF475569, 0xFFF8FAFC, 0xFF334155, 0xFF1E293B, 0xFF38BDF8, 0xFFBAE6FD)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.PANDA,
            displayName = "Panda",
            defaultPetName = "Bambo",
            themeTag = "Calm Presence",
            isFree = false,
            isImplemented = false,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Cub", "Coming soon", 0.8f, 1.1f, 0.9f, 0.6f),
                PetStageSpec(PetStage.YOUNG, "Young Panda", "Coming soon", 0.9f, 1.0f, 0.95f, 0.7f),
                PetStageSpec(PetStage.ELITE, "Bamboo Monk", "Coming soon", 1.0f, 0.96f, 1.0f, 0.8f),
                PetStageSpec(PetStage.LEGENDARY, "Zen Guardian", "Coming soon", 1.05f, 0.95f, 1.02f, 0.9f)
            ),
            coat = PetCoatPalette(0xFFFFFFFF, 0xFFF1F5F9, 0xFF1E293B, 0xFFFFFFFF, 0xFF0F172A, 0xFF334155, 0xFF10B981, 0xFF6EE7B7)
        )
    )

    fun specFor(id: PetSpeciesId): PetSpeciesSpec =
        allSpecies.firstOrNull { it.id == id } ?: allSpecies.first()
}

package com.evorez.executing.domain.rewards

import kotlinx.serialization.Serializable

@Serializable
enum class PetSpeciesId(val assetFolder: String) {
    CAT("cat"),
    KITSUNE("kitsune"),
    PHOENIX("phoenix"),
    DRAGON("dragon"),
    WOLF("wolf"),
    PANDA("panda")
}

@Serializable
enum class PetStage(
    val index: Int,
    val label: String,
    val assetKey: String,
    val minBestStreak: Int,
    val maxBestStreakInclusive: Int?
) {
    BABY(0, "Baby", "baby", 0, 6),
    YOUNG(1, "Young", "young", 7, 29),
    ELITE(2, "Elite", "elite", 30, 89),
    LEGENDARY(3, "Legendary", "legendary", 90, null);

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

data class PetStageAsset(
    val stage: PetStage,
    val assetPath: String
)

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
) {
    /** Canonical still WebP asset path per stage (`pets/<species>/<stage>.webp`). */
    val stageAssets: List<PetStageAsset>
        get() = PetStage.entries.map { stage ->
            PetStageAsset(
                stage = stage,
                assetPath = "pets/${id.assetFolder}/${stage.assetKey}.webp"
            )
        }

    fun stageAssetPath(stage: PetStage): String =
        "pets/${id.assetFolder}/${stage.assetKey}.webp"

    fun stageCutoutAssetPath(stage: PetStage): String =
        "pets/${id.assetFolder}/${stage.assetKey}_cutout.webp"
}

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
            isImplemented = true,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "1-Tail Kit", "Curious & Sprightly", 0.8f, 1.1f, 1.0f, 0.8f),
                PetStageSpec(PetStage.YOUNG, "3-Tail Fox", "Graceful & Playful", 0.9f, 1.0f, 1.0f, 0.95f),
                PetStageSpec(PetStage.ELITE, "5-Tail Mystic", "Serene & Radiant", 1.0f, 0.96f, 1.05f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "9-Tail Kitsune", "Celestial Spirit", 1.05f, 0.95f, 1.1f, 1.2f)
            ),
            coat = PetCoatPalette(0xFFFFFFFF, 0xFFFDF2F4, 0xFFE11D48, 0xFFFFF8F9, 0xFFDC2626, 0xFFFB7185, 0xFFDC2626, 0xFFFFA5B4)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.PHOENIX,
            displayName = "Phoenix",
            defaultPetName = "Solis",
            themeTag = "Comeback Firebird",
            isFree = false,
            isImplemented = true,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Ember Chick", "Warm & Chirpy", 0.8f, 1.1f, 0.9f, 0.7f),
                PetStageSpec(PetStage.YOUNG, "Fledgling", "Bright & Spirited", 0.9f, 1.0f, 0.95f, 0.9f),
                PetStageSpec(PetStage.ELITE, "Phoenix", "Blazing & Swift", 1.0f, 0.96f, 1.0f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "Solar Phoenix", "Immortal Flame", 1.05f, 0.95f, 1.05f, 1.2f)
            ),
            coat = PetCoatPalette(0xFFFFE57F, 0xFFFF7A2F, 0xFFB91C1C, 0xFFFFF8E1, 0xFFF59E0B, 0xFFFB923C, 0xFFFEF08A, 0xFFF97316)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.DRAGON,
            displayName = "Dragon",
            defaultPetName = "Draco",
            themeTag = "Power & Mastery",
            isFree = false,
            isImplemented = true,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Hatchling", "Spunky & Keen", 0.8f, 1.1f, 0.9f, 0.75f),
                PetStageSpec(PetStage.YOUNG, "Drake", "Bold & Vigilant", 0.9f, 1.0f, 0.95f, 0.9f),
                PetStageSpec(PetStage.ELITE, "Winged Dragon", "Soaring & Strong", 1.0f, 0.96f, 1.0f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "Elder Dragon", "Aurora Sovereign", 1.06f, 0.95f, 1.05f, 1.2f)
            ),
            coat = PetCoatPalette(0xFF6EE7B7, 0xFF10B981, 0xFF065F46, 0xFFD1FAE5, 0xFF047857, 0xFF34D399, 0xFFFBBF24, 0xFFFEF08A)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.WOLF,
            displayName = "Wolf",
            defaultPetName = "Lupa",
            themeTag = "Steadfast Discipline",
            isFree = false,
            isImplemented = true,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Pup", "Loyal & Bouncy", 0.8f, 1.1f, 0.9f, 0.7f),
                PetStageSpec(PetStage.YOUNG, "Young Wolf", "Steady & Sharp", 0.9f, 1.0f, 0.95f, 0.9f),
                PetStageSpec(PetStage.ELITE, "Alpha", "Resolute & Calm", 1.0f, 0.96f, 1.02f, 1.05f),
                PetStageSpec(PetStage.LEGENDARY, "Moon Wolf", "Lunar Guardian", 1.05f, 0.95f, 1.08f, 1.15f)
            ),
            coat = PetCoatPalette(0xFFE2E8F0, 0xFF94A3B8, 0xFF475569, 0xFFF8FAFC, 0xFF334155, 0xFF1E293B, 0xFF38BDF8, 0xFFBAE6FD)
        ),
        PetSpeciesSpec(
            id = PetSpeciesId.PANDA,
            displayName = "Panda",
            defaultPetName = "Bambo",
            themeTag = "Calm Presence",
            isFree = false,
            isImplemented = true,
            stages = listOf(
                PetStageSpec(PetStage.BABY, "Cub", "Cozy & Gentle", 0.8f, 1.1f, 0.9f, 0.6f),
                PetStageSpec(PetStage.YOUNG, "Young Panda", "Munching & Chill", 0.9f, 1.0f, 0.95f, 0.7f),
                PetStageSpec(PetStage.ELITE, "Bamboo Monk", "Balanced & Peaceful", 1.0f, 0.96f, 1.0f, 0.8f),
                PetStageSpec(PetStage.LEGENDARY, "Zen Guardian", "Serene Master", 1.05f, 0.95f, 1.02f, 0.9f)
            ),
            coat = PetCoatPalette(0xFFFFFFFF, 0xFFF1F5F9, 0xFF1E293B, 0xFFFFFFFF, 0xFF0F172A, 0xFF334155, 0xFF10B981, 0xFF6EE7B7)
        )
    )

    fun specFor(id: PetSpeciesId): PetSpeciesSpec =
        allSpecies.firstOrNull { it.id == id } ?: allSpecies.first()
}

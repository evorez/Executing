package `in`.evorez.executing.domain.model

import `in`.evorez.executing.domain.engine.EntitlementState
import kotlinx.serialization.Serializable

@Serializable
enum class DiaryLibraryLayout(val label: String) {
    BOOKSHELF("Bookshelf"),
    COMPACT_LIST("List")
}

@Serializable
enum class DiarySortOrder(val label: String) {
    LAST_ACTIVITY("Recent Activity"),
    NAME("Name"),
    CREATED_AT("Created"),
    CUSTOM("Custom Order")
}

@Serializable
enum class DiaryCoverTier {
    FREE,
    PREMIUM
}

enum class DiaryCoverMaterialKind {
    LEATHER_GRAIN,
    LINEN_WEAVE,
    KRAFT_FIBER,
    CLOTH_HARDCOVER,
    MATTE_PAPER,
    SILK_SATIN,
    MARBLE_VEIN,
    DEEP_COSMOS,
    WOOD_ANTIQUE,
    METALLIC_FOIL
}

enum class DiaryCoverArtworkKind {
    CLASSIC_BORDER,
    LINEN_MONOGRAM,
    KRAFT_STAMP,
    CREST_BOOKPLATE,
    MINIMAL_RULE,
    BOTANICAL_VINE,
    BOTANICAL_GARDEN,
    OBSIDIAN_FOIL_SEAL,
    VICTORIAN_FILIGREE,
    SAKURA_BRANCH,
    GALAXY_NEBULA,
    ROYAL_EMERALD_CREST,
    ROSE_GOLD_MARBLE,
    MOONLIT_PEAKS,
    GOLDEN_CONSTELLATIONS,
    OCEAN_WAVES,
    TRAVEL_COMPASS,
    LAVENDER_SPRIG,
    ACADEMIA_ARCH,
    CHERRY_NIGHT_LANTERN,
    ANTIQUE_SPINE_BANDS,
    AURORA_RIBBONS,
    CELESTIAL_SUN_MOON,
    COFFEE_STEAM_RING,
    CHAMPAGNE_FRAME,
    EXECUTIVE_CHEVRON,
    AUTUMN_LEAVES,
    EVOREZ_SIGNATURE
}

data class DiaryCoverSpec(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val tier: DiaryCoverTier,
    val baseColorHex: Long,
    val secondaryColorHex: Long,
    val accentHex: Long,
    val foilHex: Long,
    val titleColorHex: Long,
    val spineColorHex: Long,
    val defaultRibbonHex: Long,
    val material: DiaryCoverMaterialKind,
    val artwork: DiaryCoverArtworkKind,
    val hasCornerProtectors: Boolean = false,
    val hasElasticStrap: Boolean = false,
    val hasSpineStitching: Boolean = true,
    val isDarkCover: Boolean = true
)

object DiaryCoverCatalog {

    val ALL_COVERS: List<DiaryCoverSpec> = listOf(
        // --- FREE COVER COLLECTION (01..08) ---
        DiaryCoverSpec(
            id = "cover_01_classic_black_leather",
            number = 1,
            title = "Classic Black Leather",
            subtitle = "Fine grain calfskin with blind deboss",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFF1A1B1E,
            secondaryColorHex = 0xFF121316,
            accentHex = 0xFF3A3D45,
            foilHex = 0xFFC7B28E,
            titleColorHex = 0xFFEAE5DA,
            spineColorHex = 0xFF111214,
            defaultRibbonHex = 0xFF9F1D2E,
            material = DiaryCoverMaterialKind.LEATHER_GRAIN,
            artwork = DiaryCoverArtworkKind.CLASSIC_BORDER,
            hasElasticStrap = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_02_ivory_linen",
            number = 2,
            title = "Ivory Linen",
            subtitle = "Woven Japanese cloth & subtle monogram",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFFF2ECE0,
            secondaryColorHex = 0xFFE5DDD0,
            accentHex = 0xFFC9BEA8,
            foilHex = 0xFF7D6B52,
            titleColorHex = 0xFF332D26,
            spineColorHex = 0xFFE3DAC9,
            defaultRibbonHex = 0xFF8C7355,
            material = DiaryCoverMaterialKind.LINEN_WEAVE,
            artwork = DiaryCoverArtworkKind.LINEN_MONOGRAM,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_03_kraft_paper",
            number = 3,
            title = "Kraft Paper",
            subtitle = "Raw organic mill stock with stitched spine",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFFC6A175,
            secondaryColorHex = 0xFFB08A5E,
            accentHex = 0xFF785735,
            foilHex = 0xFF4A331C,
            titleColorHex = 0xFF2E1E0F,
            spineColorHex = 0xFFA27B50,
            defaultRibbonHex = 0xFF5D4024,
            material = DiaryCoverMaterialKind.KRAFT_FIBER,
            artwork = DiaryCoverArtworkKind.KRAFT_STAMP,
            hasElasticStrap = true,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_04_crimson_hardcover",
            number = 4,
            title = "Crimson Hardcover",
            subtitle = "Deep carmine cloth with classic crest",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFF781927,
            secondaryColorHex = 0xFF56101B,
            accentHex = 0xFFB24A59,
            foilHex = 0xFFE6C88A,
            titleColorHex = 0xFFFDF4E7,
            spineColorHex = 0xFF4B0D16,
            defaultRibbonHex = 0xFFE0B866,
            material = DiaryCoverMaterialKind.CLOTH_HARDCOVER,
            artwork = DiaryCoverArtworkKind.CREST_BOOKPLATE,
            hasCornerProtectors = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_05_midnight_blue",
            number = 5,
            title = "Midnight Blue",
            subtitle = "Deep indigo bookcloth with silver rule",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFF162447,
            secondaryColorHex = 0xFF0E1730,
            accentHex = 0xFF415A8A,
            foilHex = 0xFFC8D3E8,
            titleColorHex = 0xFFF0F4FC,
            spineColorHex = 0xFF0B1328,
            defaultRibbonHex = 0xFF93A8D6,
            material = DiaryCoverMaterialKind.CLOTH_HARDCOVER,
            artwork = DiaryCoverArtworkKind.MINIMAL_RULE,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_06_minimal_white",
            number = 6,
            title = "Minimal White",
            subtitle = "Gallery snow card with hairline frame",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFFF9F9F7,
            secondaryColorHex = 0xFFEDEDEA,
            accentHex = 0xFFD0D0CC,
            foilHex = 0xFF3E3E42,
            titleColorHex = 0xFF1D1D20,
            spineColorHex = 0xFFE8E8E4,
            defaultRibbonHex = 0xFF52525B,
            material = DiaryCoverMaterialKind.MATTE_PAPER,
            artwork = DiaryCoverArtworkKind.MINIMAL_RULE,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_07_forest_green",
            number = 7,
            title = "Forest Green",
            subtitle = "Moss bookcloth & botanical leaf linework",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFF1D3B2B,
            secondaryColorHex = 0xFF13271C,
            accentHex = 0xFF4E7A5F,
            foilHex = 0xFFD9C79E,
            titleColorHex = 0xFFF2EDE0,
            spineColorHex = 0xFF102218,
            defaultRibbonHex = 0xFFB89B62,
            material = DiaryCoverMaterialKind.LINEN_WEAVE,
            artwork = DiaryCoverArtworkKind.BOTANICAL_VINE,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_08_graphite",
            number = 8,
            title = "Graphite",
            subtitle = "Architectural slate matte cover",
            tier = DiaryCoverTier.FREE,
            baseColorHex = 0xFF33363C,
            secondaryColorHex = 0xFF24272B,
            accentHex = 0xFF5D636E,
            foilHex = 0xFFD5D9E0,
            titleColorHex = 0xFFF4F6FA,
            spineColorHex = 0xFF1D1F23,
            defaultRibbonHex = 0xFF94A3B8,
            material = DiaryCoverMaterialKind.MATTE_PAPER,
            artwork = DiaryCoverArtworkKind.EXECUTIVE_CHEVRON,
            hasElasticStrap = true,
            isDarkCover = true
        ),

        // --- PREMIUM DESIGNER COLLECTION (09..30) ---
        DiaryCoverSpec(
            id = "cover_09_obsidian_gold",
            number = 9,
            title = "Obsidian & Gold",
            subtitle = "Satin obsidian with 24k foil emblem",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF0C0D10,
            secondaryColorHex = 0xFF191B20,
            accentHex = 0xFFD4AF37,
            foilHex = 0xFFF0D27A,
            titleColorHex = 0xFFF7E7B4,
            spineColorHex = 0xFF07080A,
            defaultRibbonHex = 0xFFD4AF37,
            material = DiaryCoverMaterialKind.LEATHER_GRAIN,
            artwork = DiaryCoverArtworkKind.OBSIDIAN_FOIL_SEAL,
            hasCornerProtectors = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_10_vintage_victorian",
            number = 10,
            title = "Vintage Victorian Diary",
            subtitle = "Burnished oxblood with ornate filigree",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF4B2123,
            secondaryColorHex = 0xFF331416,
            accentHex = 0xFFB88D48,
            foilHex = 0xFFE2C383,
            titleColorHex = 0xFFF6E7C9,
            spineColorHex = 0xFF280F11,
            defaultRibbonHex = 0xFFCFA75E,
            material = DiaryCoverMaterialKind.LEATHER_GRAIN,
            artwork = DiaryCoverArtworkKind.VICTORIAN_FILIGREE,
            hasCornerProtectors = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_11_japanese_sakura",
            number = 11,
            title = "Japanese Sakura",
            subtitle = "Soft sakura silk with drifting petals",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFFF7E4E8,
            secondaryColorHex = 0xFFEDCDD4,
            accentHex = 0xFFD37D95,
            foilHex = 0xFF8C4A5E,
            titleColorHex = 0xFF3E1F29,
            spineColorHex = 0xFFE4BEC7,
            defaultRibbonHex = 0xFFC96883,
            material = DiaryCoverMaterialKind.SILK_SATIN,
            artwork = DiaryCoverArtworkKind.SAKURA_BRANCH,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_12_midnight_galaxy",
            number = 12,
            title = "Midnight Galaxy",
            subtitle = "Deep cosmic indigo & stardust nebula",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF10132C,
            secondaryColorHex = 0xFF21174A,
            accentHex = 0xFF7B61FF,
            foilHex = 0xFFE8E4FF,
            titleColorHex = 0xFFF5F3FF,
            spineColorHex = 0xFF0A0C1D,
            defaultRibbonHex = 0xFF9F8CFF,
            material = DiaryCoverMaterialKind.DEEP_COSMOS,
            artwork = DiaryCoverArtworkKind.GALAXY_NEBULA,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_13_botanical_garden",
            number = 13,
            title = "Botanical Garden",
            subtitle = "Sage linen with pressed fern illustration",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFFDDE6DA,
            secondaryColorHex = 0xFFC6D6C2,
            accentHex = 0xFF436A4E,
            foilHex = 0xFF2C4A34,
            titleColorHex = 0xFF1E3424,
            spineColorHex = 0xFFB8CAB4,
            defaultRibbonHex = 0xFF4F7A5B,
            material = DiaryCoverMaterialKind.LINEN_WEAVE,
            artwork = DiaryCoverArtworkKind.BOTANICAL_GARDEN,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_14_royal_emerald",
            number = 14,
            title = "Royal Emerald",
            subtitle = "Jewel-toned velvet cloth & gold bezel",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF0D4433,
            secondaryColorHex = 0xFF072B20,
            accentHex = 0xFF248F6C,
            foilHex = 0xFFE9C97B,
            titleColorHex = 0xFFFDF3D7,
            spineColorHex = 0xFF052018,
            defaultRibbonHex = 0xFFE5BD64,
            material = DiaryCoverMaterialKind.SILK_SATIN,
            artwork = DiaryCoverArtworkKind.ROYAL_EMERALD_CREST,
            hasCornerProtectors = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_15_marble_rose_gold",
            number = 15,
            title = "Marble & Rose Gold",
            subtitle = "Carrara veining with copper-rose foil",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFFF5F1F0,
            secondaryColorHex = 0xFFE9DFDC,
            accentHex = 0xFFC98C7C,
            foilHex = 0xFFB87061,
            titleColorHex = 0xFF3E2924,
            spineColorHex = 0xFFE0D2CE,
            defaultRibbonHex = 0xFFC98272,
            material = DiaryCoverMaterialKind.MARBLE_VEIN,
            artwork = DiaryCoverArtworkKind.ROSE_GOLD_MARBLE,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_16_moonlit_mountains",
            number = 16,
            title = "Moonlit Mountains",
            subtitle = "Layered twilight ridges under silver moon",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF182438,
            secondaryColorHex = 0xFF0E1624,
            accentHex = 0xFF4E6F9A,
            foilHex = 0xFFE5EEFA,
            titleColorHex = 0xFFF1F6FC,
            spineColorHex = 0xFF0A101B,
            defaultRibbonHex = 0xFF8AAAD4,
            material = DiaryCoverMaterialKind.MATTE_PAPER,
            artwork = DiaryCoverArtworkKind.MOONLIT_PEAKS,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_17_golden_constellations",
            number = 17,
            title = "Golden Constellations",
            subtitle = "Celestial sky map embossed in warm gold",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF131B2E,
            secondaryColorHex = 0xFF0C1220,
            accentHex = 0xFFD9AE4E,
            foilHex = 0xFFF4D582,
            titleColorHex = 0xFFFAEBBE,
            spineColorHex = 0xFF080D17,
            defaultRibbonHex = 0xFFD9AE4E,
            material = DiaryCoverMaterialKind.DEEP_COSMOS,
            artwork = DiaryCoverArtworkKind.GOLDEN_CONSTELLATIONS,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_18_ocean_depths",
            number = 18,
            title = "Ocean Depths",
            subtitle = "Abyssal teal & rhythmic tide contours",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF0C3042,
            secondaryColorHex = 0xFF071D29,
            accentHex = 0xFF2F8FA8,
            foilHex = 0xFFB8E6EE,
            titleColorHex = 0xFFE6F8FB,
            spineColorHex = 0xFF05151E,
            defaultRibbonHex = 0xFF56BDD4,
            material = DiaryCoverMaterialKind.SILK_SATIN,
            artwork = DiaryCoverArtworkKind.OCEAN_WAVES,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_19_vintage_travel",
            number = 19,
            title = "Vintage Travel Journal",
            subtitle = "Saddle tan leather with compass rose",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF6B4427,
            secondaryColorHex = 0xFF4D2F1A,
            accentHex = 0xFFD2A46D,
            foilHex = 0xFFF0D4A8,
            titleColorHex = 0xFFFDF0DB,
            spineColorHex = 0xFF3E2413,
            defaultRibbonHex = 0xFFC78F4F,
            material = DiaryCoverMaterialKind.LEATHER_GRAIN,
            artwork = DiaryCoverArtworkKind.TRAVEL_COMPASS,
            hasElasticStrap = true,
            hasCornerProtectors = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_20_lavender_dreams",
            number = 20,
            title = "Lavender Dreams",
            subtitle = "Mist violet linen with dried lavender",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFFE7E0F5,
            secondaryColorHex = 0xFFD5CAE9,
            accentHex = 0xFF7D63AD,
            foilHex = 0xFF543F80,
            titleColorHex = 0xFF2E2147,
            spineColorHex = 0xFFC9BCE0,
            defaultRibbonHex = 0xFF8B6EC2,
            material = DiaryCoverMaterialKind.LINEN_WEAVE,
            artwork = DiaryCoverArtworkKind.LAVENDER_SPRIG,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_21_dark_academia",
            number = 21,
            title = "Dark Academia",
            subtitle = "Espresso cloth, arched plaque & brass",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF28201B,
            secondaryColorHex = 0xFF1A1411,
            accentHex = 0xFF8F6B43,
            foilHex = 0xFFD8B884,
            titleColorHex = 0xFFF2E5CE,
            spineColorHex = 0xFF140F0C,
            defaultRibbonHex = 0xFF8A2B2B,
            material = DiaryCoverMaterialKind.CLOTH_HARDCOVER,
            artwork = DiaryCoverArtworkKind.ACADEMIA_ARCH,
            hasCornerProtectors = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_22_cherry_blossom_night",
            number = 22,
            title = "Cherry Blossom Night",
            subtitle = "Moonlit ink silk with glowing sakura",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF1B1626,
            secondaryColorHex = 0xFF110D19,
            accentHex = 0xFFE586A2,
            foilHex = 0xFFF7C6D4,
            titleColorHex = 0xFFFBE9EE,
            spineColorHex = 0xFF0C0913,
            defaultRibbonHex = 0xFFE586A2,
            material = DiaryCoverMaterialKind.SILK_SATIN,
            artwork = DiaryCoverArtworkKind.CHERRY_NIGHT_LANTERN,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_23_antique_library",
            number = 23,
            title = "Antique Library",
            subtitle = "Raised spine ribs & marbled bookplate",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF3E2A1E,
            secondaryColorHex = 0xFF281A12,
            accentHex = 0xFFA67C46,
            foilHex = 0xFFE6C587,
            titleColorHex = 0xFFF5E6C8,
            spineColorHex = 0xFF20140D,
            defaultRibbonHex = 0xFFC59B56,
            material = DiaryCoverMaterialKind.WOOD_ANTIQUE,
            artwork = DiaryCoverArtworkKind.ANTIQUE_SPINE_BANDS,
            hasCornerProtectors = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_24_aurora_borealis",
            number = 24,
            title = "Aurora Borealis",
            subtitle = "Polar night sky with emerald-violet arc",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF0B1C24,
            secondaryColorHex = 0xFF161332,
            accentHex = 0xFF3CE0B0,
            foilHex = 0xFFBFF5E8,
            titleColorHex = 0xFFEAFDF8,
            spineColorHex = 0xFF071117,
            defaultRibbonHex = 0xFF4FD9B6,
            material = DiaryCoverMaterialKind.DEEP_COSMOS,
            artwork = DiaryCoverArtworkKind.AURORA_RIBBONS,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_25_celestial_sun_moon",
            number = 25,
            title = "Celestial Sun & Moon",
            subtitle = "Nocturne navy & gold solar-lunar dial",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF14182F,
            secondaryColorHex = 0xFF0C0E1F,
            accentHex = 0xFFE2B659,
            foilHex = 0xFFF5D88D,
            titleColorHex = 0xFFFCF0CF,
            spineColorHex = 0xFF080A17,
            defaultRibbonHex = 0xFFE2B659,
            material = DiaryCoverMaterialKind.CLOTH_HARDCOVER,
            artwork = DiaryCoverArtworkKind.CELESTIAL_SUN_MOON,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_26_coffee_poetry",
            number = 26,
            title = "Coffee & Poetry",
            subtitle = "Roasted mocha paper & espresso ring",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF53392A,
            secondaryColorHex = 0xFF3B261B,
            accentHex = 0xFFD4AC84,
            foilHex = 0xFFF2DFC7,
            titleColorHex = 0xFFFAF0E3,
            spineColorHex = 0xFF2E1D14,
            defaultRibbonHex = 0xFFC59366,
            material = DiaryCoverMaterialKind.KRAFT_FIBER,
            artwork = DiaryCoverArtworkKind.COFFEE_STEAM_RING,
            hasElasticStrap = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_27_minimal_luxury_champagne",
            number = 27,
            title = "Minimal Luxury Champagne",
            subtitle = "Warm champagne satin & champagne foil",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFFEADDC9,
            secondaryColorHex = 0xFFDAC8AE,
            accentHex = 0xFFA4834C,
            foilHex = 0xFF8C6B35,
            titleColorHex = 0xFF342714,
            spineColorHex = 0xFFD1BC9D,
            defaultRibbonHex = 0xFFA68650,
            material = DiaryCoverMaterialKind.SILK_SATIN,
            artwork = DiaryCoverArtworkKind.CHAMPAGNE_FRAME,
            isDarkCover = false
        ),
        DiaryCoverSpec(
            id = "cover_28_black_silver_executive",
            number = 28,
            title = "Black & Silver Executive",
            subtitle = "Brushed carbon leather & sterling strip",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF141619,
            secondaryColorHex = 0xFF0B0C0E,
            accentHex = 0xFFB8C0CC,
            foilHex = 0xFFE4E9F0,
            titleColorHex = 0xFFF3F6FA,
            spineColorHex = 0xFF07080A,
            defaultRibbonHex = 0xFFBAC4D4,
            material = DiaryCoverMaterialKind.METALLIC_FOIL,
            artwork = DiaryCoverArtworkKind.EXECUTIVE_CHEVRON,
            hasElasticStrap = true,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_29_autumn_forest",
            number = 29,
            title = "Autumn Forest",
            subtitle = "Terracotta linen & amber maple leaves",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF6B3222,
            secondaryColorHex = 0xFF4D2115,
            accentHex = 0xFFD98E47,
            foilHex = 0xFFF4CFA2,
            titleColorHex = 0xFFFAF0E2,
            spineColorHex = 0xFF3E190F,
            defaultRibbonHex = 0xFFD98E47,
            material = DiaryCoverMaterialKind.LINEN_WEAVE,
            artwork = DiaryCoverArtworkKind.AUTUMN_LEAVES,
            isDarkCover = true
        ),
        DiaryCoverSpec(
            id = "cover_30_evorez_signature",
            number = 30,
            title = "EVOREZ Signature Edition",
            subtitle = "Monolith obsidian, precision red X & gold",
            tier = DiaryCoverTier.PREMIUM,
            baseColorHex = 0xFF0A0B0E,
            secondaryColorHex = 0xFF14161B,
            accentHex = 0xFFFF2E3B,
            foilHex = 0xFFE6C577,
            titleColorHex = 0xFFFFFFFF,
            spineColorHex = 0xFF050608,
            defaultRibbonHex = 0xFFFF2E3B,
            material = DiaryCoverMaterialKind.METALLIC_FOIL,
            artwork = DiaryCoverArtworkKind.EVOREZ_SIGNATURE,
            hasCornerProtectors = true,
            hasElasticStrap = true,
            isDarkCover = true
        )
    )

    val DEFAULT_COVER_ID: String = ALL_COVERS.first().id

    fun findById(id: String?): DiaryCoverSpec =
        ALL_COVERS.firstOrNull { it.id == id } ?: ALL_COVERS.first()

    fun isFree(id: String?): Boolean = findById(id).tier == DiaryCoverTier.FREE
}

@Serializable
enum class DiaryTitleAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Serializable
data class DiaryCustomCoverConfig(
    val titleVisible: Boolean = true,
    val textColorHex: Long = 0xFFFFFFFF,
    val fontCategory: DiaryFontCategory = DiaryFontCategory.ELEGANT_SERIF,
    val titleAlignment: DiaryTitleAlignment = DiaryTitleAlignment.CENTER,
    val imageDimming: Float = 0.28f,
    val showDecorativeBorder: Boolean = true,
    val cropZoom: Float = 1.0f,
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f
)

@Serializable
enum class DiaryPaperPattern(val label: String, val isPremium: Boolean = false) {
    BLANK("Blank", false),
    CLASSIC_RULED("Classic Ruled", false),
    NARROW_RULED("Narrow Ruled", false),
    WIDE_RULED("Wide Ruled", false),
    DOTTED("Dotted", false),
    SQUARE_GRID("Square Grid", false),
    GRAPH_PAPER("Graph Paper", true),
    CORNELL_NOTES("Cornell Notes", true),
    VINTAGE_RULED("Vintage Ruled", true),
    JOURNAL_MARGIN("Journal Margin", true),
    MINIMAL_DASHED("Minimal Dashed", true),
    MUSIC_STAFF("Music Staff", true)
}

@Serializable
enum class DiaryPaperMaterial(
    val label: String,
    val paperHex: Long,
    val defaultLineHex: Long,
    val isDark: Boolean,
    val isPremium: Boolean = false,
    val defaultTextureIntensity: Float = 0.25f
) {
    SNOW_WHITE("Snow White", 0xFFFFFFFF, 0xFFD9DEE6, false, false, 0.08f),
    PEARL_WHITE("Pearl White", 0xFFFBF9F5, 0xFFDAD5CC, false, false, 0.14f),
    WARM_IVORY("Warm Ivory", 0xFFFAF3E3, 0xFFD8CCB4, false, false, 0.28f),
    CREAM("Cream", 0xFFF5ECD8, 0xFFD2C3A6, false, false, 0.30f),
    NATURAL_PAPER("Natural Paper", 0xFFF0E8D9, 0xFFC7BBA3, false, false, 0.36f),
    VINTAGE_PARCHMENT("Vintage Parchment", 0xFFEDE0C4, 0xFFB8A37E, false, true, 0.48f),
    SEPIA("Sepia", 0xFFE6D4B4, 0xFFAD9670, false, true, 0.44f),
    KRAFT_BROWN("Kraft Brown", 0xFFD3B48C, 0xFF8C6B47, false, true, 0.55f),
    PASTEL_PINK("Pastel Pink", 0xFFFCEEF2, 0xFFE2C3CE, false, true, 0.18f),
    LAVENDER("Lavender", 0xFFF3EFFB, 0xFFCEC3E4, false, true, 0.18f),
    SAGE_GREEN("Sage Green", 0xFFEFF5EE, 0xFFC2D4C0, false, true, 0.22f),
    SKY_BLUE("Sky Blue", 0xFFEEF5FB, 0xFFC0D3E6, false, true, 0.18f),
    MIDNIGHT("Midnight", 0xFF101829, 0xFF283654, true, false, 0.12f),
    OBSIDIAN("Obsidian", 0xFF141519, 0xFF2A2D36, true, true, 0.10f),
    AMOLED_BLACK("Pure AMOLED Black", 0xFF000000, 0xFF22242A, true, false, 0.0f),
    CUSTOM_HEX("Custom HEX", 0xFFFAF3E3, 0xFFD8CCB4, false, true, 0.22f)
}

@Serializable
enum class DiaryFontCategory(val label: String, val isPremium: Boolean = false) {
    DEFAULT("Default", false),
    ELEGANT_SERIF("Elegant Serif", false),
    HANDWRITING("Handwriting", false),
    CLEAN_SANS("Clean Sans", false),
    MONOSPACE("Monospace", true)
}

enum class DiaryInkOption(val label: String, val hex: Long, val isPremium: Boolean = false) {
    BLACK("Ink Black", 0xFF1B1C20, false),
    ROYAL_BLUE("Royal Blue", 0xFF1E4AD4, false),
    NAVY("Midnight Navy", 0xFF162B5A, false),
    GRAPHITE("Graphite", 0xFF474B54, false),
    CRIMSON("Fountain Crimson", 0xFFA61E34, true),
    EMERALD("Forest Emerald", 0xFF155E44, true),
    BROWN("Walnut Sepia", 0xFF5A3924, true),
    PURPLE("Plum Violet", 0xFF5B2C84, true),
    WHITE("Chalk White", 0xFFF4F6FA, false)
}

@Serializable
enum class DiaryReadingMode(val label: String) {
    CONTINUOUS("Continuous Notebook"),
    PHYSICAL_PAGES("Physical Pages")
}

@Serializable
enum class DiaryOpeningAnimation(val label: String) {
    REALISTIC_COVER("Realistic Cover"),
    PAGE_TURN("Page Turn"),
    SLIDE("Page Slide"),
    FADE("Soft Fade"),
    INSTANT("Instant")
}

@Serializable
enum class DiaryTextAlignment(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right"),
    JUSTIFY("Justify")
}

@Serializable
data class DiaryNotebookAppearance(
    val paperPattern: DiaryPaperPattern = DiaryPaperPattern.CLASSIC_RULED,
    val paperMaterial: DiaryPaperMaterial = DiaryPaperMaterial.WARM_IVORY,
    val customPaperHex: Long = 0xFFFAF3E3,
    val customLineHex: Long = 0xFFD8CCB4,
    val useCustomLineColor: Boolean = false,
    val lineThicknessDp: Float = 1.0f,
    val lineOpacity: Float = 0.65f,
    val lineSpacingMultiplier: Float = 1.48f,
    val horizontalMarginDp: Float = 22f,
    val showLeftMarginLine: Boolean = true,
    val showDecorativeBorder: Boolean = false,
    val showPageNumbers: Boolean = true,
    val paperTextureIntensity: Float = 0.25f,
    val spineShadowIntensity: Float = 0.35f,
    val showHeader: Boolean = true,
    val showDate: Boolean = true,
    val fontCategory: DiaryFontCategory = DiaryFontCategory.ELEGANT_SERIF,
    val inkColorHex: Long = DiaryInkOption.BLACK.hex,
    val hasExplicitCustomInk: Boolean = false,
    val penOpacity: Float = 0.96f,
    val textWeight: Int = 400,
    val fontSizeSp: Float = 16.5f,
    val letterSpacingEm: Float = 0.0f,
    val paragraphSpacingDp: Float = 10f,
    val textAlignment: DiaryTextAlignment = DiaryTextAlignment.START,
    val firstLineIndentDp: Float = 0f,
    val subtleGlowOnDarkPaper: Boolean = false,
    val readingMode: DiaryReadingMode = DiaryReadingMode.CONTINUOUS,
    val openingAnimation: DiaryOpeningAnimation = DiaryOpeningAnimation.REALISTIC_COVER,
    val defaultTemplateId: String = "free_writing"
) {
    fun effectivePaperHex(): Long =
        if (paperMaterial == DiaryPaperMaterial.CUSTOM_HEX) customPaperHex else paperMaterial.paperHex

    fun effectiveLineHex(): Long =
        if (useCustomLineColor) customLineHex else paperMaterial.defaultLineHex

    fun effectiveIsDarkPaper(): Boolean = isHexColorDark(effectivePaperHex())
}

fun isHexColorDark(argbHex: Long): Boolean {
    val r = ((argbHex shr 16) and 0xFF) / 255.0
    val g = ((argbHex shr 8) and 0xFF) / 255.0
    val b = (argbHex and 0xFF) / 255.0
    val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
    return lum < 0.42
}

fun recommendedDefaultInkForPaper(paperHex: Long): Long =
    if (isHexColorDark(paperHex)) 0xFFF2F4F8 else 0xFF1B1C20

@Serializable
enum class DiaryWeatherOption(val code: String, val emoji: String, val label: String) {
    NONE("", "", "None"),
    SUNNY("SUNNY", "☀️", "Sunny"),
    CLOUDY("CLOUDY", "⛅", "Cloudy"),
    RAINY("RAINY", "🌧️", "Rainy"),
    STORMY("STORMY", "⛈️", "Stormy"),
    SNOWY("SNOWY", "❄️", "Snowy"),
    WINDY("WINDY", "🍃", "Breezy"),
    NIGHT("NIGHT", "🌙", "Starry Night");

    companion object {
        fun fromCode(code: String?): DiaryWeatherOption =
            entries.firstOrNull { it.code.equals(code.orEmpty(), ignoreCase = true) } ?: NONE
    }
}

@Serializable
enum class DiarySketchTool(val label: String, val isPremium: Boolean = false) {
    PEN("Pen", false),
    PENCIL("Pencil", false),
    HIGHLIGHTER("Highlighter", true),
    ERASER("Eraser", false)
}

@Serializable
data class DiaryStrokePoint(
    val x: Float,
    val y: Float,
    val p: Float = 1.0f
)

@Serializable
data class DiaryStroke(
    val tool: DiarySketchTool = DiarySketchTool.PEN,
    val colorHex: Long = 0xFF1B1C20,
    val strokeWidthFraction: Float = 0.006f,
    val opacity: Float = 1.0f,
    val points: List<DiaryStrokePoint> = emptyList()
)

@Serializable
data class DiaryPhotoCrop(
    val zoom: Float = 1.0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

enum class DiaryStickerCategory(val label: String) {
    EMOTIONS("Emotions"),
    PRODUCTIVITY("Productivity"),
    NATURE("Nature"),
    FLOWERS("Flowers"),
    STARS("Stars"),
    WEATHER("Weather"),
    COFFEE("Coffee"),
    STUDY("Study"),
    TRAVEL("Travel"),
    FITNESS("Fitness"),
    HEARTS("Hearts"),
    MINIMAL_STATIONERY("Minimal Stationery")
}

enum class DiaryDecorationKind(val label: String) {
    STICKER("Sticker"),
    WASHI_TAPE("Washi Tape"),
    STICKY_NOTE("Sticky Note"),
    PAPER_CLIP("Paper Clip"),
    CORNER("Decorative Corner"),
    DATE_STAMP("Date Stamp")
}

data class DiaryStickerItem(
    val key: String,
    val category: DiaryStickerCategory,
    val glyph: String,
    val label: String,
    val tintHex: Long,
    val isPremium: Boolean = true
)

data class DiaryStationeryPreset(
    val key: String,
    val kind: DiaryDecorationKind,
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val isPremium: Boolean = true
)

object DiaryStickerCatalog {
    val STICKERS: List<DiaryStickerItem> = listOf(
        // Emotions
        DiaryStickerItem("emo_peace", DiaryStickerCategory.EMOTIONS, "😌", "Calm", 0xFFF59E0B, false),
        DiaryStickerItem("emo_joy", DiaryStickerCategory.EMOTIONS, "✨", "Radiant", 0xFFEAB308, false),
        DiaryStickerItem("emo_reflect", DiaryStickerCategory.EMOTIONS, "🪞", "Reflective", 0xFF6366F1, true),
        DiaryStickerItem("emo_grateful", DiaryStickerCategory.EMOTIONS, "🙏", "Grateful", 0xFFEC4899, false),
        // Productivity
        DiaryStickerItem("prod_check", DiaryStickerCategory.PRODUCTIVITY, "☑️", "Done", 0xFF10B981, false),
        DiaryStickerItem("prod_focus", DiaryStickerCategory.PRODUCTIVITY, "🎯", "Focus", 0xFFEF4444, true),
        DiaryStickerItem("prod_hourglass", DiaryStickerCategory.PRODUCTIVITY, "⏳", "Deep Work", 0xFF0EA5E9, true),
        DiaryStickerItem("prod_spark", DiaryStickerCategory.PRODUCTIVITY, "⚡", "Momentum", 0xFFF97316, true),
        // Nature
        DiaryStickerItem("nat_leaf", DiaryStickerCategory.NATURE, "🌿", "Fern", 0xFF22C55E, true),
        DiaryStickerItem("nat_pine", DiaryStickerCategory.NATURE, "🌲", "Pine", 0xFF15803D, true),
        DiaryStickerItem("nat_mountain", DiaryStickerCategory.NATURE, "🏔️", "Summit", 0xFF64748B, true),
        // Flowers
        DiaryStickerItem("flw_sakura", DiaryStickerCategory.FLOWERS, "🌸", "Sakura", 0xFFF472B6, true),
        DiaryStickerItem("flw_lavender", DiaryStickerCategory.FLOWERS, "🪻", "Lavender", 0xFF8B5CF6, true),
        DiaryStickerItem("flw_sunflower", DiaryStickerCategory.FLOWERS, "🌻", "Sunflower", 0xFFFACC15, true),
        // Stars
        DiaryStickerItem("str_star", DiaryStickerCategory.STARS, "⭐", "Gold Star", 0xFFEAB308, false),
        DiaryStickerItem("str_crescent", DiaryStickerCategory.STARS, "🌙", "Crescent", 0xFFFCD34D, true),
        DiaryStickerItem("str_constellation", DiaryStickerCategory.STARS, "💫", "Orbit", 0xFF818CF8, true),
        // Weather
        DiaryStickerItem("wth_sun", DiaryStickerCategory.WEATHER, "☀️", "Sunbeam", 0xFFF59E0B, true),
        DiaryStickerItem("wth_rain", DiaryStickerCategory.WEATHER, "🌧️", "Raindrop", 0xFF38BDF8, true),
        DiaryStickerItem("wth_rainbow", DiaryStickerCategory.WEATHER, "🌈", "After Rain", 0xFFEC4899, true),
        // Coffee
        DiaryStickerItem("cof_cup", DiaryStickerCategory.COFFEE, "☕", "Espresso", 0xFF78350F, true),
        DiaryStickerItem("cof_matcha", DiaryStickerCategory.COFFEE, "🍵", "Matcha", 0xFF16A34A, true),
        DiaryStickerItem("cof_croissant", DiaryStickerCategory.COFFEE, "🥐", "Morning Café", 0xFFD97706, true),
        // Study
        DiaryStickerItem("sty_book", DiaryStickerCategory.STUDY, "📖", "Open Book", 0xFF2563EB, true),
        DiaryStickerItem("sty_fountain", DiaryStickerCategory.STUDY, "🖋️", "Fountain Pen", 0xFF334155, true),
        DiaryStickerItem("sty_bulb", DiaryStickerCategory.STUDY, "💡", "Insight", 0xFFEAB308, true),
        // Travel
        DiaryStickerItem("trv_compass", DiaryStickerCategory.TRAVEL, "🧭", "Compass", 0xFF0F766E, true),
        DiaryStickerItem("trv_plane", DiaryStickerCategory.TRAVEL, "✈️", "Flight", 0xFF0284C7, true),
        DiaryStickerItem("trv_postage", DiaryStickerCategory.TRAVEL, "📮", "Postcard", 0xFFDC2626, true),
        // Fitness
        DiaryStickerItem("fit_run", DiaryStickerCategory.FITNESS, "🏃", "Stride", 0xFFEA580C, true),
        DiaryStickerItem("fit_drop", DiaryStickerCategory.FITNESS, "💧", "Hydrate", 0xFF06B6D4, true),
        DiaryStickerItem("fit_medal", DiaryStickerCategory.FITNESS, "🏅", "Milestone", 0xFFCA8A04, true),
        // Hearts
        DiaryStickerItem("hrt_warm", DiaryStickerCategory.HEARTS, "🤎", "Warm Heart", 0xFF92400E, true),
        DiaryStickerItem("hrt_rose", DiaryStickerCategory.HEARTS, "🩷", "Blush Heart", 0xFFEC4899, false),
        DiaryStickerItem("hrt_spark", DiaryStickerCategory.HEARTS, "💖", "Cherish", 0xFFF43F5E, true),
        // Minimal Stationery
        DiaryStickerItem("min_seal", DiaryStickerCategory.MINIMAL_STATIONERY, "🔖", "Tab", 0xFF991B1B, false),
        DiaryStickerItem("min_wax", DiaryStickerCategory.MINIMAL_STATIONERY, "Wax", "Wax Seal", 0xFF881337, true),
        DiaryStickerItem("min_bracket", DiaryStickerCategory.MINIMAL_STATIONERY, "❖", "Ornament", 0xFF52525B, false)
    )

    val STATIONERY_PRESETS: List<DiaryStationeryPreset> = listOf(
        DiaryStationeryPreset("washi_sakura", DiaryDecorationKind.WASHI_TAPE, "Sakura Washi", 0xFFF3B8C8, 0xFFE68EA5, true),
        DiaryStationeryPreset("washi_sage", DiaryDecorationKind.WASHI_TAPE, "Sage Grid Washi", 0xFFB8D1BC, 0xFF6B9472, true),
        DiaryStationeryPreset("washi_gold", DiaryDecorationKind.WASHI_TAPE, "Gold Foil Washi", 0xFFE9C97B, 0xFFB8923A, true),
        DiaryStationeryPreset("sticky_butter", DiaryDecorationKind.STICKY_NOTE, "Butter Sticky Note", 0xFFFFF3B0, 0xFFE5CE6B, false),
        DiaryStationeryPreset("sticky_blush", DiaryDecorationKind.STICKY_NOTE, "Blush Sticky Note", 0xFFFFDCE5, 0xFFE6A5B8, true),
        DiaryStationeryPreset("clip_brass", DiaryDecorationKind.PAPER_CLIP, "Brass Paper Clip", 0xFFD4A853, 0xFF8C6822, false),
        DiaryStationeryPreset("clip_black", DiaryDecorationKind.PAPER_CLIP, "Matte Black Clip", 0xFF27272A, 0xFF52525B, false),
        DiaryStationeryPreset("corner_gold", DiaryDecorationKind.CORNER, "Brass Photo Corner", 0xFFCFA552, 0xFF7D5D1E, true),
        DiaryStationeryPreset("stamp_date", DiaryDecorationKind.DATE_STAMP, "Archival Date Stamp", 0xFF9F1D2E, 0xFF5F111B, false)
    )
}

@Serializable
enum class DiaryDefaultNotebookPreset(
    val slug: String,
    val title: String,
    val subtitle: String,
    val coverId: String,
    val defaultTemplateId: String,
    val paperPattern: DiaryPaperPattern,
    val paperMaterial: DiaryPaperMaterial
) {
    MY_DIARY(
        slug = "my_diary",
        title = "My Diary",
        subtitle = "Personal daily reflections & memories",
        coverId = "cover_01_classic_black_leather",
        defaultTemplateId = "free_writing",
        paperPattern = DiaryPaperPattern.CLASSIC_RULED,
        paperMaterial = DiaryPaperMaterial.WARM_IVORY
    ),
    GRATITUDE(
        slug = "gratitude",
        title = "Gratitude",
        subtitle = "Small moments worth remembering",
        coverId = "cover_02_ivory_linen",
        defaultTemplateId = "gratitude_journal",
        paperPattern = DiaryPaperPattern.CLASSIC_RULED,
        paperMaterial = DiaryPaperMaterial.CREAM
    ),
    GOALS_DREAMS(
        slug = "goals_dreams",
        title = "Goals & Dreams",
        subtitle = "Long-horizon clarity & aspirations",
        coverId = "cover_05_midnight_blue",
        defaultTemplateId = "letter_to_future_self",
        paperPattern = DiaryPaperPattern.DOTTED,
        paperMaterial = DiaryPaperMaterial.PEARL_WHITE
    ),
    IDEAS(
        slug = "ideas",
        title = "Ideas",
        subtitle = "Sketches, sparks & unpolished drafts",
        coverId = "cover_03_kraft_paper",
        defaultTemplateId = "personal_thoughts",
        paperPattern = DiaryPaperPattern.SQUARE_GRID,
        paperMaterial = DiaryPaperMaterial.NATURAL_PAPER
    )
}

enum class DiaryCapability(val label: String, val isProposedPremium: Boolean) {
    NOTEBOOK_WRITING("Full notebook writing & organization", false),
    STANDARD_COVERS("Standard cover collection (01–08)", false),
    BASIC_PAPER_AND_INK("Core paper patterns, colors & ink", false),
    VOICE_DIARY("Encrypted voice diary & waveform playback", false),
    SEARCH_AND_CALENDAR("Calendar, search & essential notebook lock", false),
    BACKUP_AND_DATA_EXPORT("Backup, recovery, Markdown & basic exports", false),
    DESIGNER_COVERS("Designer cover collection (09–30)", true),
    EXCLUSIVE_PAPER_MATERIALS("Exclusive paper materials & patterns", true),
    CUSTOM_COVER_PHOTO("Custom cover photographs & styling", true),
    PREMIUM_TYPOGRAPHY_AND_INK("Monospace & custom ink effects", true),
    DECORATIVE_STICKERS("Decorative stickers & stationery packs", true),
    ADVANCED_SKETCH_TOOLS("Advanced highlighter & sketch palette", true),
    PREMIUM_PDF_THEMES("Notebook-styled designer PDF themes", true),
    ADVANCED_CUSTOM_TEMPLATES("Advanced custom diary templates", true)
}

/**
 * Entitlement-ready Free vs Proposed Premium capability policy.
 * Always preserves pre-billing behavior (unrestricted while enforcement is disabled)
 * and guarantees users NEVER lose access to existing writing, exports, recovery, or security.
 */
object DiaryCapabilityPolicy {
    fun isCapabilityAvailable(
        capability: DiaryCapability,
        entitlementState: EntitlementState
    ): Boolean {
        if (!capability.isProposedPremium) return true
        if (!entitlementState.enforceThemeLocks) return true
        return entitlementState.effectiveTier == AccessTier.FULL_PREMIUM
    }

    fun isCoverAccessible(coverId: String, entitlementState: EntitlementState): Boolean {
        if (DiaryCoverCatalog.isFree(coverId)) return true
        if (!entitlementState.enforceThemeLocks) return true
        return entitlementState.effectiveTier == AccessTier.FULL_PREMIUM
    }
}

@Serializable
data class DiaryExtensionSettings(
    val libraryLayout: String = DiaryLibraryLayout.BOOKSHELF.name,
    val sortOrder: String = DiarySortOrder.LAST_ACTIVITY.name,
    val memoriesEnabled: Boolean = true,
    val includeJournalTextInBackup: Boolean = true,
    val includePhotosInBackup: Boolean = true,
    val includeVoiceInBackup: Boolean = false,
    val includeCustomCoversInBackup: Boolean = true,
    val includeSketchesInBackup: Boolean = true,
    val notebookAutoRelockMinutes: Int = 5,
    val lockNotebooksOnBackground: Boolean = true,
    val screenshotProtectionForLockedPages: Boolean = true,
    val lastOpenedNotebookId: Long = 1L,
    val recentCustomTagsCsv: String = "",
    val favoriteTagsCsv: String = ""
)


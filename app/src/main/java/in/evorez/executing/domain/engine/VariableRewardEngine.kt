package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

enum class VariableRewardRarity(val label: String, val bonusXp: Int, val effectName: String) {
    COMMON("Momentum Boost", 5, "Warm Spark"),
    UNCOMMON("Insight Spark", 10, "Pulse Ring"),
    RARE("Execution Surge", 15, "Starburst Ripple"),
    EPIC("Breakthrough Cache", 20, "Celestial Sweep")
}

data class VariableAchievementDef(
    val id: String,
    val title: String,
    val description: String
)

data class VariableCosmeticDef(
    val id: String,
    val title: String,
    val description: String,
    val isTemporary: Boolean = false,
    val durationHours: Int = 0
)

@Serializable
data class TemporaryVariableCosmeticGrant(
    val cosmeticId: String,
    val title: String,
    val activatedAtMillis: Long,
    val expiresAtMillis: Long
) {
    fun isActive(nowMillis: Long): Boolean =
        expiresAtMillis > activatedAtMillis && nowMillis >= activatedAtMillis && nowMillis < expiresAtMillis
}

object VariableRewardCatalog {
    val ACHIEVEMENTS: List<VariableAchievementDef> = listOf(
        VariableAchievementDef("ach_first_spark", "First Spark", "Earned a surprise breakthrough while executing."),
        VariableAchievementDef("ach_steady_pulse", "Steady Pulse", "Discovered an insight cache on a scheduled day."),
        VariableAchievementDef("ach_iron_focus", "Iron Focus", "Uncovered a rare momentum surge."),
        VariableAchievementDef("ach_quiet_giant", "Quiet Giant", "Kept showing up without chasing noise."),
        VariableAchievementDef("ach_rhythm_keeper", "Rhythm Keeper", "Maintained deliberate consistency."),
        VariableAchievementDef("ach_deep_builder", "Deep Builder", "Built compounding progress brick by brick.")
    )

    val COSMETICS: List<VariableCosmeticDef> = listOf(
        VariableCosmeticDef("cos_amber_crest", "Amber Crest Frame", "Warm gold highlight accent inside Ranks & Rewards."),
        VariableCosmeticDef("cos_obsidian_edge", "Obsidian Edge Trim", "Sharp monochrome metallic profile trim."),
        VariableCosmeticDef("cos_prism_halo", "Prism Halo", "Subtle multi-tone rank badge shimmer."),
        VariableCosmeticDef("cos_dawn_ribbon", "Dawn Ribbon", "Collector's discipline ribbon in your vault.")
    )

    val TEMPORARY_COSMETICS: List<VariableCosmeticDef> = listOf(
        VariableCosmeticDef(
            id = "temp_cos_solar_flare",
            title = "24h Solar Flare Glow",
            description = "Temporary 24-hour golden card shimmer on your Ranks & Rewards header.",
            isTemporary = true,
            durationHours = 24
        ),
        VariableCosmeticDef(
            id = "temp_cos_aurora_trail",
            title = "24h Aurora Trail",
            description = "Temporary 24-hour cyan-violet highlight ribbon.",
            isTemporary = true,
            durationHours = 24
        ),
        VariableCosmeticDef(
            id = "temp_cos_crimson_pulse",
            title = "24h Crimson Pulse",
            description = "Temporary 24-hour high-contrast crimson completion spark.",
            isTemporary = true,
            durationHours = 24
        )
    )

    fun achievementById(id: String): VariableAchievementDef? = ACHIEVEMENTS.firstOrNull { it.id == id }
    fun cosmeticById(id: String): VariableCosmeticDef? =
        COSMETICS.firstOrNull { it.id == id } ?: TEMPORARY_COSMETICS.firstOrNull { it.id == id }
}

data class VariableRewardOutcome(
    val ledgerEntry: RewardLedgerEntryEntity,
    val rarity: VariableRewardRarity,
    val bonusXp: Int,
    val quote: DailyQuote? = null,
    val unlockedAchievement: VariableAchievementDef? = null,
    val unlockedCosmetic: VariableCosmeticDef? = null,
    val temporaryCosmeticGrant: TemporaryVariableCosmeticGrant? = null,
    val cappedByDailyLimit: Boolean = false
)

/**
 * Deterministic, bounded, auditable Variable Rewards engine.
 * - Preserves all base rewards.
 * - Uses deterministic ledger keys (`var_habit_<habitId>_<dateIso>`, `var_focus_<session>_<dateIso>`) to prevent farming.
 * - Enforces configurable daily bonus XP cap and daily surprise roll limit.
 * - Supports temporary 24h cosmetic grants, history audit, optional disable, and clean revocation on Undo.
 */
object VariableRewardEngine {

    const val SOURCE_BASE_XP = "BASE_XP"
    const val SOURCE_VARIABLE_BONUS = "VARIABLE_BONUS"
    const val SOURCE_BOSS_VICTORY = "BOSS_VICTORY"
    const val SOURCE_PROGRAM_COMPLETION = "PROGRAM_COMPLETION"
    const val DEFAULT_DAILY_ROLL_LIMIT = 5

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeTemporaryCosmetics(list: List<TemporaryVariableCosmeticGrant>): String =
        json.encodeToString(list.takeLast(32))

    fun decodeTemporaryCosmetics(raw: String): List<TemporaryVariableCosmeticGrant> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<TemporaryVariableCosmeticGrant>>(raw) }.getOrDefault(emptyList())
    }

    fun activeTemporaryCosmetics(
        raw: String,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): List<TemporaryVariableCosmeticGrant> =
        decodeTemporaryCosmetics(raw).filter { it.isActive(nowMillis) }

    fun ledgerKeyForHabitDate(habitId: Long, dateIso: String): String =
        "var_habit_${habitId}_$dateIso"

    fun bossLedgerKeyForWeek(weekStartIso: String): String =
        "boss_victory_$weekStartIso"

    fun programLedgerKey(programId: String, enrollmentId: Long): String =
        "program_complete_${programId}_$enrollmentId"

    fun ledgerKeyForFocusSession(sessionToken: String, dateIso: String): String =
        "var_focus_${sessionToken}_$dateIso"

    fun todayVariableRewardRollCount(entries: List<RewardLedgerEntryEntity>, dateIso: String): Int =
        entries.count { !it.isRevoked && it.sourceType == SOURCE_VARIABLE_BONUS && it.dateIso == dateIso }

    fun createBossVictoryEntry(
        weekStartIso: String,
        dateIso: String,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): RewardLedgerEntryEntity = RewardLedgerEntryEntity(
        ledgerKey = bossLedgerKeyForWeek(weekStartIso),
        dateIso = dateIso,
        sourceType = SOURCE_BOSS_VICTORY,
        xpDelta = BossFightEngine.BOSS_VICTORY_XP_BONUS,
        rarityTier = VariableRewardRarity.EPIC.name,
        bonusQuoteId = null,
        achievementId = null,
        cosmeticId = null,
        isRevoked = false,
        createdAtMillis = nowMillis,
        updatedAtMillis = nowMillis
    )

    fun createProgramCompletionEntry(
        programId: String,
        enrollmentId: Long,
        dateIso: String,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): RewardLedgerEntryEntity = RewardLedgerEntryEntity(
        ledgerKey = programLedgerKey(programId, enrollmentId),
        dateIso = dateIso,
        sourceType = SOURCE_PROGRAM_COMPLETION,
        xpDelta = 0,
        rarityTier = VariableRewardRarity.RARE.name,
        bonusQuoteId = null,
        achievementId = ProgramCompletionBadges.badgeIdForProgram(programId),
        cosmeticId = null,
        isRevoked = false,
        createdAtMillis = nowMillis,
        updatedAtMillis = nowMillis
    )

    fun evaluateForFocusCompletion(
        sessionToken: String,
        dateIso: String,
        existingEntries: List<RewardLedgerEntryEntity>,
        unlockedAchievements: Set<String>,
        unlockedCosmetics: Set<String>,
        dailyXpCap: Int = 50,
        nowMillis: Long = SystemExecutingClock.nowMillis(),
        dailyRollLimit: Int = DEFAULT_DAILY_ROLL_LIMIT
    ): VariableRewardOutcome? {
        val key = ledgerKeyForFocusSession(sessionToken, dateIso)
        if (existingEntries.any { it.ledgerKey == key && !it.isRevoked }) return null
        if (todayVariableRewardRollCount(existingEntries, dateIso) >= dailyRollLimit.coerceAtLeast(1)) return null
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$sessionToken|$dateIso|executing_focus_var_v1".toByteArray(Charsets.UTF_8))
        val roll = (digest[0].toInt() and 0xFF)
        if (roll >= 90) return null
        val rarity = when {
            roll < 8 -> VariableRewardRarity.EPIC
            roll < 24 -> VariableRewardRarity.RARE
            roll < 52 -> VariableRewardRarity.UNCOMMON
            else -> VariableRewardRarity.COMMON
        }
        val usedToday = todayGrantedVariableXp(existingEntries, dateIso)
        val remainingCap = (dailyXpCap.coerceAtLeast(0) - usedToday).coerceAtLeast(0)
        val grantedXp = minOf(rarity.bonusXp, remainingCap)
        val quote = if (rarity != VariableRewardRarity.COMMON) {
            val pool = DailyQuoteCatalog.ALL_QUOTES
            pool[(digest[1].toInt() and 0xFF) % pool.size]
        } else null
        val achievement = if (rarity == VariableRewardRarity.RARE || rarity == VariableRewardRarity.EPIC) {
            VariableRewardCatalog.ACHIEVEMENTS.firstOrNull { it.id !in unlockedAchievements }
        } else null
        val cosmetic = if (rarity == VariableRewardRarity.EPIC) {
            VariableRewardCatalog.COSMETICS.firstOrNull { it.id !in unlockedCosmetics }
        } else null
        val tempCosmeticDef = if (cosmetic == null && (rarity == VariableRewardRarity.RARE || rarity == VariableRewardRarity.EPIC)) {
            VariableRewardCatalog.TEMPORARY_COSMETICS[(digest[2].toInt() and 0xFF) % VariableRewardCatalog.TEMPORARY_COSMETICS.size]
        } else null
        val tempGrant = tempCosmeticDef?.let {
            TemporaryVariableCosmeticGrant(
                cosmeticId = it.id,
                title = it.title,
                activatedAtMillis = nowMillis,
                expiresAtMillis = nowMillis + it.durationHours.toLong() * EntitlementResolver.MILLIS_PER_HOUR
            )
        }
        if (grantedXp == 0 && quote == null && achievement == null && cosmetic == null && tempGrant == null) return null
        val entry = RewardLedgerEntryEntity(
            ledgerKey = key,
            dateIso = dateIso,
            sourceType = SOURCE_VARIABLE_BONUS,
            xpDelta = grantedXp,
            rarityTier = rarity.name,
            bonusQuoteId = quote?.id,
            achievementId = achievement?.id,
            cosmeticId = cosmetic?.id ?: tempCosmeticDef?.id,
            isRevoked = false,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
        return VariableRewardOutcome(
            ledgerEntry = entry,
            rarity = rarity,
            bonusXp = grantedXp,
            quote = quote,
            unlockedAchievement = achievement,
            unlockedCosmetic = cosmetic ?: tempCosmeticDef,
            temporaryCosmeticGrant = tempGrant,
            cappedByDailyLimit = grantedXp < rarity.bonusXp
        )
    }

    fun todayGrantedVariableXp(entries: List<RewardLedgerEntryEntity>, dateIso: String): Int =
        entries.asSequence()
            .filter { !it.isRevoked && it.sourceType == SOURCE_VARIABLE_BONUS && it.dateIso == dateIso }
            .sumOf { it.xpDelta.coerceAtLeast(0) }

    fun totalActiveLedgerXp(entries: List<RewardLedgerEntryEntity>): Int =
        entries.asSequence()
            .filter { !it.isRevoked }
            .sumOf { it.xpDelta.coerceAtLeast(0) }

    fun evaluateForHabitCompletion(
        habitId: Long,
        dateIso: String,
        existingEntries: List<RewardLedgerEntryEntity>,
        unlockedAchievements: Set<String>,
        unlockedCosmetics: Set<String>,
        dailyXpCap: Int = 50,
        nowMillis: Long = SystemExecutingClock.nowMillis(),
        dailyRollLimit: Int = DEFAULT_DAILY_ROLL_LIMIT
    ): VariableRewardOutcome? {
        val key = ledgerKeyForHabitDate(habitId, dateIso)
        // Never duplicate an already active reward for the same habit + date
        if (existingEntries.any { it.ledgerKey == key && !it.isRevoked }) {
            return null
        }
        if (todayVariableRewardRollCount(existingEntries, dateIso) >= dailyRollLimit.coerceAtLeast(1)) {
            return null
        }

        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$habitId|$dateIso|executing_var_v1".toByteArray(Charsets.UTF_8))
        val roll = (digest[0].toInt() and 0xFF) // 0..255

        // ~35% chance (roll < 90)
        if (roll >= 90) return null

        val rarity = when {
            roll < 8 -> VariableRewardRarity.EPIC
            roll < 24 -> VariableRewardRarity.RARE
            roll < 52 -> VariableRewardRarity.UNCOMMON
            else -> VariableRewardRarity.COMMON
        }

        val usedToday = todayGrantedVariableXp(existingEntries, dateIso)
        val remainingCap = (dailyXpCap.coerceAtLeast(0) - usedToday).coerceAtLeast(0)
        val grantedXp = minOf(rarity.bonusXp, remainingCap)

        val quote = if (rarity == VariableRewardRarity.UNCOMMON || rarity == VariableRewardRarity.RARE || rarity == VariableRewardRarity.EPIC) {
            val pool = DailyQuoteCatalog.ALL_QUOTES
            val qIdx = (digest[1].toInt() and 0xFF) % pool.size
            pool[qIdx]
        } else null

        val achievement = if (rarity == VariableRewardRarity.RARE || rarity == VariableRewardRarity.EPIC) {
            VariableRewardCatalog.ACHIEVEMENTS.firstOrNull { it.id !in unlockedAchievements }
        } else null

        val cosmetic = if (rarity == VariableRewardRarity.EPIC) {
            VariableRewardCatalog.COSMETICS.firstOrNull { it.id !in unlockedCosmetics }
        } else null

        val tempCosmeticDef = if (cosmetic == null && (rarity == VariableRewardRarity.RARE || rarity == VariableRewardRarity.EPIC)) {
            VariableRewardCatalog.TEMPORARY_COSMETICS[(digest[2].toInt() and 0xFF) % VariableRewardCatalog.TEMPORARY_COSMETICS.size]
        } else null
        val tempGrant = tempCosmeticDef?.let {
            TemporaryVariableCosmeticGrant(
                cosmeticId = it.id,
                title = it.title,
                activatedAtMillis = nowMillis,
                expiresAtMillis = nowMillis + it.durationHours.toLong() * EntitlementResolver.MILLIS_PER_HOUR
            )
        }

        if (grantedXp == 0 && quote == null && achievement == null && cosmetic == null && tempGrant == null) {
            return null
        }

        val entry = RewardLedgerEntryEntity(
            ledgerKey = key,
            dateIso = dateIso,
            sourceType = SOURCE_VARIABLE_BONUS,
            xpDelta = grantedXp,
            rarityTier = rarity.name,
            bonusQuoteId = quote?.id,
            achievementId = achievement?.id,
            cosmeticId = cosmetic?.id ?: tempCosmeticDef?.id,
            isRevoked = false,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
        return VariableRewardOutcome(
            ledgerEntry = entry,
            rarity = rarity,
            bonusXp = grantedXp,
            quote = quote,
            unlockedAchievement = achievement,
            unlockedCosmetic = cosmetic ?: tempCosmeticDef,
            temporaryCosmeticGrant = tempGrant,
            cappedByDailyLimit = grantedXp < rarity.bonusXp
        )
    }
}

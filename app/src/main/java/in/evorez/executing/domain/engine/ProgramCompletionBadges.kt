package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.RewardLedgerEntryEntity

enum class ProgramBadgeShape {
    SHIELD,
    HEXAGON,
    LAUREL,
    STAR_COMPASS,
    OCTAGON,
    CREST
}

enum class ProgramBadgeMotif {
    OPEN_BOOK,
    BOLT,
    FLAME,
    COMPASS,
    CRYSTAL,
    WAVES,
    CROWN,
    SUNRISE
}

data class ProgramCompletionBadgeSpec(
    val programId: String,
    val badgeId: String,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val shape: ProgramBadgeShape,
    val motif: ProgramBadgeMotif,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long
)

data class EarnedProgramBadge(
    val spec: ProgramCompletionBadgeSpec,
    val isUnlocked: Boolean,
    val unlockedDateIso: String?
)

/**
 * Pure domain registry for Guided Program & 7-Day Book Challenge completion badges.
 * Stored as xpDelta = 0 entries in reward_ledger, strictly separate from Discipline Ranks
 * and never granting Premium entitlements.
 */
object ProgramCompletionBadges {

    val PROGRAM_BADGES: List<ProgramCompletionBadgeSpec> = listOf(
        ProgramCompletionBadgeSpec(
            programId = "study_reset",
            badgeId = "program_study_reset",
            title = "Scholar's Rhythm",
            subtitle = "Completed Study Reset",
            categoryLabel = "Learning",
            shape = ProgramBadgeShape.CREST,
            motif = ProgramBadgeMotif.OPEN_BOOK,
            primaryHex = 0xFF3B82F6,
            secondaryHex = 0xFF1D4ED8,
            accentHex = 0xFF93C5FD
        ),
        ProgramCompletionBadgeSpec(
            programId = "fitness_foundations",
            badgeId = "program_fitness_foundations",
            title = "Iron Foundation",
            subtitle = "Completed Fitness Foundations",
            categoryLabel = "Health",
            shape = ProgramBadgeShape.HEXAGON,
            motif = ProgramBadgeMotif.FLAME,
            primaryHex = 0xFFEF4444,
            secondaryHex = 0xFFB91C1C,
            accentHex = 0xFFFCA5A5
        ),
        ProgramCompletionBadgeSpec(
            programId = "deep_work",
            badgeId = "program_deep_work",
            title = "Deep Architect",
            subtitle = "Completed Deep Work",
            categoryLabel = "Focus",
            shape = ProgramBadgeShape.OCTAGON,
            motif = ProgramBadgeMotif.BOLT,
            primaryHex = 0xFF6366F1,
            secondaryHex = 0xFF4338CA,
            accentHex = 0xFFC7D2FE
        ),
        ProgramCompletionBadgeSpec(
            programId = "digital_balance",
            badgeId = "program_digital_balance",
            title = "Calm Mind",
            subtitle = "Completed Digital Balance",
            categoryLabel = "Balance",
            shape = ProgramBadgeShape.LAUREL,
            motif = ProgramBadgeMotif.WAVES,
            primaryHex = 0xFF14B8A6,
            secondaryHex = 0xFF0F766E,
            accentHex = 0xFF99F6E4
        ),
        ProgramCompletionBadgeSpec(
            programId = "morning_discipline",
            badgeId = "program_morning_discipline",
            title = "Dawn Starter",
            subtitle = "Completed Morning Discipline",
            categoryLabel = "Routine",
            shape = ProgramBadgeShape.STAR_COMPASS,
            motif = ProgramBadgeMotif.SUNRISE,
            primaryHex = 0xFFF59E0B,
            secondaryHex = 0xFFB45309,
            accentHex = 0xFFFDE68A
        ),
        ProgramCompletionBadgeSpec(
            programId = "consistency_builder",
            badgeId = "program_consistency_builder",
            title = "Steady Chain",
            subtitle = "Completed Consistency Builder",
            categoryLabel = "Discipline",
            shape = ProgramBadgeShape.HEXAGON,
            motif = ProgramBadgeMotif.CRYSTAL,
            primaryHex = 0xFF10B981,
            secondaryHex = 0xFF047857,
            accentHex = 0xFFA7F3D0
        ),
        ProgramCompletionBadgeSpec(
            programId = "developer_growth",
            badgeId = "program_developer_growth",
            title = "Staff Craft",
            subtitle = "Completed Developer Growth",
            categoryLabel = "Engineering",
            shape = ProgramBadgeShape.OCTAGON,
            motif = ProgramBadgeMotif.BOLT,
            primaryHex = 0xFF0EA5E9,
            secondaryHex = 0xFF0369A1,
            accentHex = 0xFFBAE6FD
        ),
        ProgramCompletionBadgeSpec(
            programId = "creator_momentum",
            badgeId = "program_creator_momentum",
            title = "Relentless Maker",
            subtitle = "Completed Creator Momentum",
            categoryLabel = "Creation",
            shape = ProgramBadgeShape.CREST,
            motif = ProgramBadgeMotif.FLAME,
            primaryHex = 0xFFEC4899,
            secondaryHex = 0xFFBE185D,
            accentHex = 0xFFFBCFE8
        ),
        ProgramCompletionBadgeSpec(
            programId = "digital_detox",
            badgeId = "program_digital_detox",
            title = "Digital Autonomy",
            subtitle = "Completed 21-Day Digital Detox",
            categoryLabel = "21-Day Challenge",
            shape = ProgramBadgeShape.SHIELD,
            motif = ProgramBadgeMotif.WAVES,
            primaryHex = 0xFF0D9488,
            secondaryHex = 0xFF115E59,
            accentHex = 0xFF5EEAD4
        ),
        ProgramCompletionBadgeSpec(
            programId = "executor_90",
            badgeId = "program_executor_90",
            title = "90-Day Executor",
            subtitle = "Completed 90-Day Executor Challenge",
            categoryLabel = "90-Day Mastery",
            shape = ProgramBadgeShape.SHIELD,
            motif = ProgramBadgeMotif.CROWN,
            primaryHex = 0xFFD97706,
            secondaryHex = 0xFF92400E,
            accentHex = 0xFFFDE047
        )
    )

    fun badgeIdForProgram(programId: String): String = "program_$programId"

    fun badgeForProgram(programId: String): ProgramCompletionBadgeSpec {
        PROGRAM_BADGES.firstOrNull { it.programId == programId }?.let { return it }
        if (GuidedProgramEngine.isBookChallengeProgramId(programId)) {
            val rawBookSlug = programId.removePrefix(GuidedProgramEngine.BOOK_CHALLENGE_PREFIX)
            val prettyBook = rawBookSlug.split("_")
                .filter { it.isNotBlank() }
                .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                .ifBlank { "Library Book" }
            return ProgramCompletionBadgeSpec(
                programId = programId,
                badgeId = badgeIdForProgram(programId),
                title = "$prettyBook Finisher",
                subtitle = "Completed 7-Day Book Challenge",
                categoryLabel = "Library Challenge",
                shape = ProgramBadgeShape.LAUREL,
                motif = ProgramBadgeMotif.OPEN_BOOK,
                primaryHex = 0xFF8B5CF6,
                secondaryHex = 0xFF5B21B6,
                accentHex = 0xFFDDD6FE
            )
        }
        return ProgramCompletionBadgeSpec(
            programId = programId,
            badgeId = badgeIdForProgram(programId),
            title = "Program Finisher",
            subtitle = "Completed Guided Program",
            categoryLabel = "Program",
            shape = ProgramBadgeShape.HEXAGON,
            motif = ProgramBadgeMotif.COMPASS,
            primaryHex = 0xFF64748B,
            secondaryHex = 0xFF334155,
            accentHex = 0xFFCBD5E1
        )
    }

    fun resolveAllBadges(ledgerEntries: List<RewardLedgerEntryEntity>): List<EarnedProgramBadge> {
        val activeProgramEntries = ledgerEntries
            .filter { !it.isRevoked && it.sourceType == VariableRewardEngine.SOURCE_PROGRAM_COMPLETION }
            .associateBy { it.achievementId.orEmpty() }

        val standard = PROGRAM_BADGES.map { spec ->
            val match = activeProgramEntries[spec.badgeId]
            EarnedProgramBadge(
                spec = spec,
                isUnlocked = match != null,
                unlockedDateIso = match?.dateIso
            )
        }

        val knownIds = PROGRAM_BADGES.map { it.badgeId }.toSet()
        val extraBookBadges = activeProgramEntries.values
            .filter { it.achievementId !in knownIds && !it.achievementId.isNullOrBlank() }
            .sortedByDescending { it.createdAtMillis }
            .map { entry ->
                val rawProgramId = entry.achievementId!!.removePrefix("program_")
                EarnedProgramBadge(
                    spec = badgeForProgram(rawProgramId),
                    isUnlocked = true,
                    unlockedDateIso = entry.dateIso
                )
            }

        return standard + extraBookBadges
    }
}

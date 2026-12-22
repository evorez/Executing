package `in`.evorez.executing

import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.ui.components.DisciplineBadgePalette
import `in`.evorez.executing.ui.components.RankCelebrationDisplayModel
import `in`.evorez.executing.ui.components.RankHeaderDisplayModel
import `in`.evorez.executing.ui.navigation.Routes
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class RankBadgeAndRewardsAccessTest {

    @Test
    fun `header display model renders neutral UNRANKED below 7 days and Roman plus title when unlocked`() {
        val unrankedSnapshot = RewardsEngine.buildSnapshot(emptyList(), nowMillis = 1_000L)
        val unrankedModel = RankHeaderDisplayModel.from(
            rankingState = DisciplineRankingState(highestEarnedRank = DisciplineRank.UNRANKED),
            rewardsSnapshot = unrankedSnapshot
        )
        assertThat(unrankedModel.isUnranked).isTrue()
        assertThat(unrankedModel.label).isEqualTo("UNRANKED")
        assertThat(unrankedModel.hasClaimableReward).isFalse()

        DisciplineRank.entries.filter { it != DisciplineRank.UNRANKED }.forEach { rank ->
            val model = RankHeaderDisplayModel.from(
                rankingState = DisciplineRankingState(highestEarnedRank = rank),
                rewardsSnapshot = unrankedSnapshot
            )
            assertThat(model.isUnranked).isFalse()
            assertThat(model.label).isEqualTo("${rank.romanNumeral} · ${rank.title}")
        }
    }

    @Test
    fun `header display model surfaces claimable reward indicator and Max Aura Holder status`() {
        val records = listOf(
            RewardRecordEntity(
                rewardId = RewardRegistry.REWARD_30D_FULL_PREMIUM,
                milestoneId = DisciplineRank.DISCIPLINED.id,
                rewardType = RewardType.TEMPORARY_PREMIUM,
                status = RewardLifecycleStatus.CLAIMABLE,
                earnedAtMillis = 10_000L
            ),
            RewardRecordEntity(
                rewardId = RewardRegistry.REWARD_365D_MAX_AURA_COSMETIC,
                milestoneId = DisciplineRank.THE_EXECUTOR.id,
                rewardType = RewardType.PERMANENT_COSMETIC,
                status = RewardLifecycleStatus.COMPLETED,
                earnedAtMillis = 20_000L
            )
        )
        val snapshot = RewardsEngine.buildSnapshot(records, nowMillis = 25_000L)
        val model = RankHeaderDisplayModel.from(
            rankingState = DisciplineRankingState(highestEarnedRank = DisciplineRank.THE_EXECUTOR),
            rewardsSnapshot = snapshot
        )

        assertThat(model.hasClaimableReward).isTrue()
        assertThat(model.hasMaxAuraHolder).isTrue()
        assertThat(model.label).isEqualTo("VIII · THE EXECUTOR")
    }

    @Test
    fun `rank celebration display model includes rank title milestone and earned rewards`() {
        val initiate = RankCelebrationDisplayModel.from(DisciplineRank.INITIATE)
        assertThat(initiate.headerLabel).isEqualTo("RANK I · INITIATE")
        assertThat(initiate.milestoneLabel).isEqualTo("7-Day Genuine Execution Milestone")
        assertThat(initiate.earnedRewards.map { it.rewardId }).containsExactly(
            RewardRegistry.REWARD_7D_INITIATE_BADGE,
            RewardRegistry.REWARD_7D_LUMINA_24H
        )

        val executor = RankCelebrationDisplayModel.from(DisciplineRank.THE_EXECUTOR)
        assertThat(executor.headerLabel).isEqualTo("RANK VIII · THE EXECUTOR")
        assertThat(executor.milestoneLabel).isEqualTo("365-Day Genuine Execution Milestone")
        assertThat(executor.earnedRewards.map { it.rewardId }).containsExactly(
            RewardRegistry.REWARD_365D_EXECUTOR_BADGE,
            RewardRegistry.REWARD_365D_FULL_PREMIUM,
            RewardRegistry.REWARD_365D_MAX_AURA_COSMETIC
        )
    }

    @Test
    fun `badge palettes stay fixed and distinct per rank across all 6 editions`() {
        assertThat(AppEdition.entries.map { it.name }).containsExactly(
            "CLASSIC",
            "VERTEX",
            "NEON",
            "LUMINA",
            "MOCHI",
            "AURA"
        )
        val palettes = DisciplineRank.entries.map { DisciplineBadgePalette.colorsFor(it) }
        assertThat(palettes.toSet().size).isEqualTo(DisciplineRank.entries.size)
        assertThat(Routes.RANKS_REWARDS).isEqualTo("ranks_rewards")
    }

    @Test
    fun `celebratedRankIds persists cleanly across AppSettings JSON roundtrip`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original = AppSettings(
            onboardingCompleted = true,
            celebratedRankIds = setOf(DisciplineRank.INITIATE.id, DisciplineRank.DISCIPLINED.id)
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<AppSettings>(encoded)
        assertThat(decoded.celebratedRankIds).containsExactly(
            DisciplineRank.INITIATE.id,
            DisciplineRank.DISCIPLINED.id
        )
    }
}

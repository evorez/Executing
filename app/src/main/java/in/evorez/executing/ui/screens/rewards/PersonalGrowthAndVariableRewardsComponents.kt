package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.VariableRewardCatalog
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.theme.ExecutingTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamificationControlsAndHistoryCard(
    settings: AppSettings,
    ledgerEntries: List<RewardLedgerEntryEntity>,
    todayIso: String,
    modifier: Modifier = Modifier,
    onToggleVariableRewards: (Boolean) -> Unit,
    onSelectVariableDailyCap: (Int) -> Unit,
    onToggleVariableAnim: (Boolean) -> Unit,
    onToggleVariableSound: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    val todayVarXp = VariableRewardEngine.todayGrantedVariableXp(ledgerEntries, todayIso)
    val todayRolls = VariableRewardEngine.todayVariableRewardRollCount(ledgerEntries, todayIso)
    val totalActiveXp = VariableRewardEngine.totalActiveLedgerXp(ledgerEntries)
    val activeTempCosmetics = remember(settings.variableRewardTempCosmeticsJson) {
        VariableRewardEngine.activeTemporaryCosmetics(settings.variableRewardTempCosmeticsJson)
    }

    ExecutingCard(modifier = modifier) {
        Text(stringResource(R.string.ui_optional_rewards),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.ui_variable_rewards), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Text(stringResource(R.string.ui_bounded_surprise_xp_quotes_collectibles), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            Switch(checked = settings.variableRewardsEnabled, onCheckedChange = onToggleVariableRewards)
        }

        if (settings.variableRewardsEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            ExecutingHairlineDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "DAILY CAPS ($todayVarXp/${settings.variableRewardDailyXpCap} XP · $todayRolls/${settings.variableRewardDailyRollLimit} rolls · Total $totalActiveXp XP)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25, 50, 100).forEach { cap ->
                    ExecutingPillChip(
                        label = "$cap XP",
                        selected = settings.variableRewardDailyXpCap == cap,
                        onClick = { onSelectVariableDailyCap(cap) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_celebration_motion), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                Switch(checked = settings.variableRewardAnimationsEnabled, onCheckedChange = onToggleVariableAnim)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_reward_sound_cue), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                Switch(checked = settings.variableRewardSoundEnabled, onCheckedChange = onToggleVariableSound)
            }

            if (settings.variableRewardUnlockedAchievements.isNotEmpty() || settings.variableRewardUnlockedCosmetics.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(R.string.ui_collectibles), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    settings.variableRewardUnlockedAchievements.forEach { aid ->
                        val def = VariableRewardCatalog.achievementById(aid)
                        if (def != null) {
                            ExecutingPillChip(label = def.title, selected = true, onClick = {})
                        }
                    }
                    settings.variableRewardUnlockedCosmetics.forEach { cid ->
                        val def = VariableRewardCatalog.cosmeticById(cid)
                        if (def != null) {
                            ExecutingPillChip(label = def.title, selected = true, onClick = {})
                        }
                    }
                    activeTempCosmetics.forEach { grant ->
                        ExecutingPillChip(label = "${grant.title} (Active)", selected = true, onClick = {})
                    }
                }
            }
        }

        val recentLedger = ledgerEntries.filter { !it.isRevoked }.take(8)
        if (recentLedger.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            ExecutingHairlineDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(stringResource(R.string.ui_reward_ledger), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Spacer(modifier = Modifier.height(4.dp))
            recentLedger.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${item.dateIso} · ${item.rarityTier ?: item.sourceType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = if (item.xpDelta > 0) "+${item.xpDelta} XP" else "Badge",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent
                    )
                }
            }
        }
    }
}

data class HomePersonalGrowthState(
    val activeCommitments: List<CommitmentChallengeEntity> = emptyList(),
    val lastVariableRewardOutcome: VariableRewardOutcome? = null,
    val onCompleteCommitment: (CommitmentChallengeEntity) -> Unit = {},
    val onDismissCommitment: (CommitmentChallengeEntity) -> Unit = {},
    val onDismissVariableReward: () -> Unit = {},
    val onOpenRanksAndRewards: () -> Unit = {},
    val feedbackMilestoneBand: Int? = null,
    val onRecordFeedbackMilestone: (Int, Boolean) -> Unit = { _, _ -> },
    val onDismissFeedbackPermanently: () -> Unit = {}
)

val LocalHomePersonalGrowthState = staticCompositionLocalOf {
    HomePersonalGrowthState()
}

@Composable
fun HomePersonalGrowthStrip(
    @Suppress("UNUSED_PARAMETER") settings: AppSettings,
    modifier: Modifier = Modifier,
    state: HomePersonalGrowthState = LocalHomePersonalGrowthState.current
) {
    val colors = ExecutingTheme.colors
    val spacing = ExecutingTheme.density.listSpacing
    val showBonus = state.lastVariableRewardOutcome != null
    val firstChallenge = state.activeCommitments.firstOrNull()
    val feedbackBand = state.feedbackMilestoneBand
    if (!showBonus && firstChallenge == null && feedbackBand == null) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        val outcome = state.lastVariableRewardOutcome
        if (outcome != null) {
            ExecutingCard(elevated = true, accentBorder = true, onClick = state.onDismissVariableReward) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${outcome.rarity.label.uppercase()} BONUS · +${outcome.bonusXp} XP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                        val detail = outcome.unlockedAchievement?.title
                            ?: outcome.unlockedCosmetic?.title
                            ?: outcome.quote?.text
                            ?: "Consistency bonus recorded."
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = state.onDismissVariableReward) {
                        Text(stringResource(R.string.ui_nice), color = colors.accent)
                    }
                }
            }
        }

        if (firstChallenge != null) {
            ExecutingCard(recessed = true) {
                Text(stringResource(R.string.ui_reset_step),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = CommitmentEngine.supportivePromptFor(firstChallenge),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExecutingPillChip(
                        label = "Done",
                        selected = true,
                        onClick = { state.onCompleteCommitment(firstChallenge) }
                    )
                    ExecutingPillChip(
                        label = "Dismiss",
                        selected = false,
                        onClick = { state.onDismissCommitment(firstChallenge) }
                    )
                }
            }
        }

        if (feedbackBand != null) {
            `in`.evorez.executing.ui.components.MilestoneFeedbackCard(
                milestoneBand = feedbackBand,
                onRespondPositive = { state.onRecordFeedbackMilestone(feedbackBand, false) },
                onRespondNeedsPolish = { state.onRecordFeedbackMilestone(feedbackBand, false) },
                onSnooze = { state.onRecordFeedbackMilestone(feedbackBand, false) },
                onDismissPermanently = { state.onDismissFeedbackPermanently() }
            )
        }
    }
}

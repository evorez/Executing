package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.BossCatalog
import `in`.evorez.executing.domain.engine.BossCollectionRecord
import `in`.evorez.executing.domain.engine.BossFightEngine
import `in`.evorez.executing.domain.engine.BossTrophyCatalog
import `in`.evorez.executing.domain.engine.BossWeeklyState
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.VariableRewardCatalog
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.ui.components.BossArtworkCanvas
import `in`.evorez.executing.ui.components.BossEnvironmentCanvas
import `in`.evorez.executing.ui.components.BossTrophyCanvas
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun CompactHomeWeeklyBossCard(
    bossState: BossWeeklyState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.reduceMotion
    val bossDef = BossCatalog.byId(bossState.bossId)
    val animatedHp by animateFloatAsState(
        targetValue = bossState.hpProgress,
        animationSpec = ExecutingMotion.crispTween(reduceMotion),
        label = "homeBossHp"
    )

    ExecutingCard(
        modifier = modifier,
        onClick = onClick,
        elevated = true,
        accentBorder = bossState.isDefeated,
        customPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BossArtworkCanvas(
                artVariant = bossDef.artVariant,
                isDefeated = bossState.isDefeated,
                modifier = Modifier.size(44.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bossDef.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (bossState.isDefeated) "Defeated" else "${bossState.remainingHp}/${bossState.maxHp} HP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (bossState.isDefeated) colors.accent else colors.textSecondary
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedHp },
                    color = if (bossState.isDefeated) colors.accent else colors.danger,
                    trackColor = colors.surfaceRecessed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyBossSectionCard(
    settings: AppSettings,
    bossState: BossWeeklyState?,
    collection: List<BossCollectionRecord>,
    modifier: Modifier = Modifier,
    onSelectDifficulty: (BossDifficulty) -> Unit,
    onToggleShowOnHome: (Boolean) -> Unit,
    onToggleFocusAutoAttack: (Boolean) -> Unit = {},
    onToggleCriticalHits: (Boolean) -> Unit = {},
    onShareBossVictory: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.reduceMotion
    if (!settings.bossFightEnabled || bossState == null) return

    val bossDef = BossCatalog.byId(bossState.bossId)
    val animatedHp by animateFloatAsState(
        targetValue = bossState.hpProgress,
        animationSpec = ExecutingMotion.crispTween(reduceMotion),
        label = "detailBossHp"
    )
    val currentDiff = runCatching { BossDifficulty.valueOf(settings.bossDifficulty) }.getOrDefault(BossDifficulty.STANDARD)
    val daily = bossState.dailyBreakdown()

    ExecutingCard(
        modifier = modifier,
        elevated = true,
        accentBorder = bossState.isDefeated
    ) {
        val activeEnvironment = BossCatalog.resolveEnvironment(bossDef.id, settings.bossEnvironmentId)
        // Lightweight procedural Compose Canvas environment banner (only rendered when boss fight is active)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(ExecutingRadii.md))
        ) {
            BossEnvironmentCanvas(
                environment = activeEnvironment,
                modifier = Modifier
                    .matchParentSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BossArtworkCanvas(
                    artVariant = bossDef.artVariant,
                    isDefeated = bossState.isDefeated,
                    modifier = Modifier.size(64.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (bossState.isDefeated) {
                            "WEEKLY VICTORY · ${activeEnvironment.label.uppercase()}"
                        } else {
                            "WEEKLY BOSS · ${activeEnvironment.label.uppercase()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bossState.isDefeated) Color(activeEnvironment.accentHex) else Color(0xFFE2E8F0)
                    )
                    Text(
                        text = bossDef.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = bossDef.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "HP ${bossState.remainingHp} / ${bossState.maxHp}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = "Damage ${bossState.totalDamage} · Best ${settings.bossPersonalBestDamage}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { animatedHp },
            color = if (bossState.isDefeated) colors.accent else colors.danger,
            trackColor = colors.surfaceRecessed,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(ExecutingRadii.pill))
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Focus attacks: ${bossState.focusAttacksCount} (${bossState.focusDamageTotal} dmg)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Text(
                text = "Critical hits: ${bossState.criticalHitsCount} (+${bossState.critDamageTotal})",
                style = MaterialTheme.typography.labelSmall,
                color = if (bossState.criticalHitsCount > 0) colors.accent else colors.textSecondary
            )
        }
        if (bossState.activatedMidweek) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Midweek start · Boss HP scaled fairly to your remaining opportunities.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
        }

        if (bossState.isDefeated) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Victory! +${BossFightEngine.BOSS_VICTORY_XP_BONUS} XP recorded. Total defeated: ${settings.bossDefeatedCount}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onShareBossVictory,
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Boss Victory Card", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("DIFFICULTY", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BossDifficulty.entries.forEach { diff ->
                ExecutingPillChip(
                    label = diff.label,
                    selected = currentDiff == diff,
                    onClick = { onSelectDifficulty(diff) }
                )
            }
        }

        if (daily.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("THIS WEEK'S CONTRIBUTIONS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Spacer(modifier = Modifier.height(4.dp))
            daily.take(7).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(row.dateIso, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    val extra = buildList {
                        if (row.focusAttacks > 0) add("Focus ×${row.focusAttacks}")
                        if (row.criticalHits > 0) add("Crit ×${row.criticalHits}")
                    }.joinToString(" · ")
                    Text(
                        text = if (extra.isNotBlank()) "-${row.damage} HP ($extra)" else "-${row.damage} HP (${row.completions} done)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        ExecutingHairlineDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Compact Home Card", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Switch(checked = settings.bossShowOnHome, onCheckedChange = onToggleShowOnHome)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Focus Sessions Attack Boss", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Text("Completed 10+ min Focus sessions deal capped HP damage", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            Switch(checked = settings.bossAutoAttackOnFocusEnabled, onCheckedChange = onToggleFocusAutoAttack)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Skill-Based Critical Hits", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Text("Deterministic 1.5x hits on 3+ streak days, clean sweeps & 45m Focus", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            Switch(checked = settings.bossCriticalHitsEnabled, onCheckedChange = onToggleCriticalHits)
        }

        // Collectible Boss Trophies
        Spacer(modifier = Modifier.height(8.dp))
        ExecutingHairlineDivider()
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "BOSS TROPHIES (${settings.bossUnlockedTrophyIds.size}/${BossTrophyCatalog.ALL_TROPHIES.size})",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BossTrophyCatalog.ALL_TROPHIES.forEach { trophy ->
                val unlocked = trophy.trophyId in settings.bossUnlockedTrophyIds
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    color = if (unlocked) colors.accentSoft else colors.surfaceRecessed,
                    border = BorderStroke(1.dp, if (unlocked) colors.accentBorder else colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BossTrophyCanvas(
                            artVariant = trophy.artVariant,
                            unlocked = unlocked,
                            accentColor = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = trophy.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (unlocked) colors.textPrimary else colors.textTertiary
                            )
                            Text(
                                text = trophy.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (collection.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "BATTLE HISTORY (${collection.count { it.defeated }}/${BossCatalog.ALL_BOSSES.size} defeated)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                collection.takeLast(12).reversed().forEach { rec ->
                    val def = BossCatalog.byId(rec.bossId)
                    val summaryBits = buildList {
                        add(rec.weekStartIso)
                        if (rec.damageDealt > 0) add("${rec.damageDealt} dmg")
                        if (rec.daysTaken > 0) add("${rec.daysTaken}d")
                    }.joinToString(" · ")
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        color = if (rec.defeated) colors.accentSoft else colors.surfaceRecessed,
                        border = BorderStroke(1.dp, if (rec.defeated) colors.accentBorder else colors.borderSubtle)
                    ) {
                        Text(
                            text = "${def.name}${if (rec.defeated) " ✓" else ""} ($summaryBits)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rec.defeated) colors.accent else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamificationControlsAndHistoryCard(
    settings: AppSettings,
    ledgerEntries: List<RewardLedgerEntryEntity>,
    todayIso: String,
    modifier: Modifier = Modifier,
    onToggleBossFight: (Boolean) -> Unit,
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
        Text(
            text = "OPTIONAL GAMIFICATION",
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
                Text("Weekly Boss Fight", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Text("Opportunity-scaled weekly challenge", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            Switch(checked = settings.bossFightEnabled, onCheckedChange = onToggleBossFight)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Variable Rewards", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Text("Bounded surprise XP, quotes & collectibles", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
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
                Text("Celebration Motion", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                Switch(checked = settings.variableRewardAnimationsEnabled, onCheckedChange = onToggleVariableAnim)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Reward Sound Cue", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                Switch(checked = settings.variableRewardSoundEnabled, onCheckedChange = onToggleVariableSound)
            }

            if (settings.variableRewardUnlockedAchievements.isNotEmpty() || settings.variableRewardUnlockedCosmetics.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("COLLECTIBLES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
            Text("REWARD LEDGER", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
    val bossState: BossWeeklyState? = null,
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
    settings: AppSettings,
    modifier: Modifier = Modifier,
    state: HomePersonalGrowthState = LocalHomePersonalGrowthState.current
) {
    val colors = ExecutingTheme.colors
    val spacing = ExecutingTheme.density.listSpacing
    val showBonus = state.lastVariableRewardOutcome != null
    val showBoss = settings.bossFightEnabled && settings.bossShowOnHome && state.bossState != null
    val firstChallenge = state.activeCommitments.firstOrNull()
    val feedbackBand = state.feedbackMilestoneBand
    if (!showBonus && !showBoss && firstChallenge == null && feedbackBand == null) return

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
                        Text("Nice", color = colors.accent)
                    }
                }
            }
        }

        val boss = state.bossState
        if (showBoss && boss != null) {
            CompactHomeWeeklyBossCard(
                bossState = boss,
                onClick = state.onOpenRanksAndRewards
            )
        }

        if (firstChallenge != null) {
            ExecutingCard(recessed = true) {
                Text(
                    text = "RESET STEP",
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


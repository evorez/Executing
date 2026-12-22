package `in`.evorez.executing.ui.screens.rewards

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.backup.AchievementShareCardData
import `in`.evorez.executing.data.backup.AchievementShareCardGenerator
import `in`.evorez.executing.data.backup.ShareCardFormat
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AlternativeRewardCatalog
import `in`.evorez.executing.domain.engine.BossReconcileResult
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankRegistry
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EarnedProgramBadge
import `in`.evorez.executing.domain.engine.ProgramCompletionBadges
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.ResolvedRewardItem
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.BadgeDetailTier
import `in`.evorez.executing.ui.components.DisciplineBadgePalette
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class RanksHubTab(val label: String) {
    JOURNEY("Journey"),
    VAULT("Vault"),
    BADGES("Badges")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RanksAndRewardsScreen(
    executionStreak: ExecutionStreakSummary,
    rankingState: DisciplineRankingState,
    rewardsSnapshot: RewardsEngineSnapshot,
    entitlementState: EntitlementState,
    onBack: () -> Unit,
    onClaimReward: (String) -> Unit,
    onOpenPremiumPlans: () -> Unit = {},
    onOpenStreakDetails: () -> Unit = {},
    featuredBadgeRank: DisciplineRank? = null,
    onSelectFeaturedBadge: (DisciplineRank?) -> Unit = {},
    maxAuraEnabled: Boolean = true,
    onToggleMaxAura: (Boolean) -> Unit = {},
    activeEdition: AppEdition = AppEdition.CLASSIC,
    bossReconcile: BossReconcileResult? = null,
    rewardLedgerEntries: List<RewardLedgerEntryEntity> = emptyList(),
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit = {},
    onClaimRewardWithAlternative: (String, Boolean) -> Unit = { id, _ -> onClaimReward(id) },
    onShareBossVictory: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val appSettings = ExecutingTheme.settings
    val today = rememberCurrentLocalDate()
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val currentRank = rankingState.highestEarnedRank
    val hasMaxAuraUnlocked = rewardsSnapshot.hasMaxAuraHolderCosmetic
    val isMaxAuraActive = hasMaxAuraUnlocked && maxAuraEnabled

    var activeTab by rememberSaveable { mutableStateOf(RanksHubTab.JOURNEY) }
    var inspectedRankId by rememberSaveable { mutableStateOf<String?>(null) }
    var inspectedProgramBadgeId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingClaimRewardId by rememberSaveable { mutableStateOf<String?>(null) }
    var shareModalRankId by rememberSaveable { mutableStateOf<String?>(null) }

    val programBadges = remember(rewardLedgerEntries) {
        ProgramCompletionBadges.resolveAllBadges(rewardLedgerEntries)
    }
    val inspectedProgramBadge = remember(inspectedProgramBadgeId, programBadges) {
        inspectedProgramBadgeId?.let { id -> programBadges.firstOrNull { it.spec.badgeId == id } }
    }

    val inspectedRank = remember(inspectedRankId) {
        inspectedRankId?.let { id -> DisciplineRankRegistry.MILESTONE_RANKS.firstOrNull { it.id == id } }
    }
    val pendingClaimConfirmation = remember(pendingClaimRewardId, rewardsSnapshot.items) {
        pendingClaimRewardId?.let { id ->
            rewardsSnapshot.items.firstOrNull {
                it.definition.rewardId == id && it.record.status == RewardLifecycleStatus.CLAIMABLE
            }
        }
    }
    val shareModalRank = remember(shareModalRankId, rankingState.unlockedBadges) {
        shareModalRankId?.let { id ->
            rankingState.unlockedBadges.firstOrNull { it.rank.id == id }?.rank
        }
    }

    val readyToClaim = remember(rewardsSnapshot.items) {
        rewardsSnapshot.items.filter {
            it.record.status == RewardLifecycleStatus.CLAIMABLE ||
                it.record.status == RewardLifecycleStatus.EARNED
        }
    }
    val pendingVerificationItems = remember(rewardsSnapshot.items) {
        rewardsSnapshot.items.filter { it.record.status == RewardLifecycleStatus.PENDING_VERIFICATION }
    }
    val activeVault = remember(rewardsSnapshot.items) {
        rewardsSnapshot.items.filter { it.record.status == RewardLifecycleStatus.ACTIVE }
    }
    val permanentCollectibles = remember(rewardsSnapshot.items) {
        rewardsSnapshot.items.filter {
            it.record.status == RewardLifecycleStatus.COMPLETED &&
                (it.definition.rewardType == RewardType.BADGE ||
                    it.definition.rewardType == RewardType.PERMANENT_COSMETIC)
        }
    }
    val upcomingRewards = remember(rewardsSnapshot.items) {
        rewardsSnapshot.items.filter { it.record.status == RewardLifecycleStatus.LOCKED }
    }
    val historyItems = remember(rewardsSnapshot.items) {
        rewardsSnapshot.items.filter {
            it.record.status in setOf(
                RewardLifecycleStatus.COMPLETED,
                RewardLifecycleStatus.ACTIVE,
                RewardLifecycleStatus.PENDING_VERIFICATION,
                RewardLifecycleStatus.EXPIRED
            )
        }
    }

    val nextMilestone = rankingState.nextRank
    val nextMilestoneRewardPreview = remember(nextMilestone, rewardsSnapshot.items) {
        nextMilestone?.let { next ->
            rewardsSnapshot.items
                .filter { it.definition.milestoneId == next.id }
                .joinToString(" + ") { it.definition.title }
        }
    }

    val phase4Actions = `in`.evorez.executing.ui.components.LocalPhase4Actions.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Ranks & Rewards",
            onBack = onBack
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomClearance + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 5A: Dominant Rank Hero Card
            item {
                RankHeroCard(
                    executionStreak = executionStreak,
                    rankingState = rankingState,
                    hasMaxAura = isMaxAuraActive,
                    featuredBadgeRank = featuredBadgeRank,
                    nextRewardPreview = nextMilestoneRewardPreview,
                    liteMode = resolved.liteMode,
                    reduceMotion = reduceMotion,
                    onOpenStreakDetails = {
                        haptics.buttonPress()
                        onOpenStreakDetails()
                    },
                    onShareCard = {
                        if (currentRank != DisciplineRank.UNRANKED) {
                            haptics.buttonPress()
                            shareModalRankId = currentRank.id
                        } else {
                            haptics.buttonPress()
                            phase4Actions?.openFlexCard?.invoke(
                                `in`.evorez.executing.data.backup.FlexCardCategory.STREAK_MILESTONE
                            )
                        }
                    }
                )
            }

            item {
                val actions = `in`.evorez.executing.ui.components.LocalPhase4Actions.current
                if (actions != null) {
                    OutlinedButton(
                        onClick = {
                            haptics.buttonPress()
                            actions.openFlexCard(
                                if (currentRank != DisciplineRank.UNRANKED) {
                                    `in`.evorez.executing.data.backup.FlexCardCategory.RANK_ACHIEVEMENT
                                } else {
                                    `in`.evorez.executing.data.backup.FlexCardCategory.STREAK_MILESTONE
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Execution Flex Card")
                    }
                }
            }

            // Segmented Hub Switcher (Progressive Disclosure)
            item {
                RanksHubTabBar(
                    activeTab = activeTab,
                    claimableCount = readyToClaim.count { it.record.status == RewardLifecycleStatus.CLAIMABLE },
                    onSelectTab = { tab ->
                        haptics.buttonPress()
                        activeTab = tab
                    }
                )
            }

            when (activeTab) {
                RanksHubTab.JOURNEY -> {
                    if (appSettings.bossFightEnabled && bossReconcile != null) {
                        item(key = "weekly_boss_card") {
                            WeeklyBossSectionCard(
                                settings = appSettings,
                                bossState = bossReconcile.currentState,
                                collection = bossReconcile.collection,
                                onSelectDifficulty = { diff ->
                                    onUpdateSettings { it.copy(bossDifficulty = diff.name) }
                                },
                                onToggleShowOnHome = { show ->
                                    onUpdateSettings { it.copy(bossShowOnHome = show) }
                                },
                                onToggleFocusAutoAttack = { enabled ->
                                    onUpdateSettings {
                                        it.copy(gamificationV2 = it.gamificationV2.copy(bossAutoAttackOnFocusEnabled = enabled))
                                    }
                                },
                                onToggleCriticalHits = { enabled ->
                                    onUpdateSettings {
                                        it.copy(gamificationV2 = it.gamificationV2.copy(bossCriticalHitsEnabled = enabled))
                                    }
                                },
                                onShareBossVictory = onShareBossVictory
                            )
                        }
                    }

                    item(key = "gamification_controls_card") {
                        GamificationControlsAndHistoryCard(
                            settings = appSettings,
                            ledgerEntries = rewardLedgerEntries,
                            todayIso = today.toString(),
                            onToggleBossFight = { enabled ->
                                onUpdateSettings { it.copy(bossFightEnabled = enabled) }
                            },
                            onToggleVariableRewards = { enabled ->
                                onUpdateSettings { it.copy(variableRewardsEnabled = enabled) }
                            },
                            onSelectVariableDailyCap = { cap ->
                                onUpdateSettings { it.copy(variableRewardDailyXpCap = cap) }
                            },
                            onToggleVariableAnim = { enabled ->
                                onUpdateSettings { it.copy(variableRewardAnimationsEnabled = enabled) }
                            },
                            onToggleVariableSound = { enabled ->
                                onUpdateSettings { it.copy(variableRewardSoundEnabled = enabled) }
                            }
                        )
                    }

                    // 5C: Interactive Vertical Milestone Journey
                    item {
                        MilestoneJourneyHeader(
                            rankingState = rankingState,
                            onJumpToCurrent = {
                                haptics.buttonPress()
                                val targetRank = rankingState.nextRank ?: rankingState.highestEarnedRank
                                val idxInMilestones = DisciplineRankRegistry.MILESTONE_RANKS.indexOf(targetRank)
                                if (idxInMilestones >= 0) {
                                    coroutineScope.launch {
                                        val extraOffset = if (appSettings.bossFightEnabled && bossReconcile != null) 5 else 4
                                        val listItemIndex = extraOffset + idxInMilestones
                                        if (reduceMotion) {
                                            listState.scrollToItem(listItemIndex)
                                        } else {
                                            listState.animateScrollToItem(listItemIndex)
                                        }
                                    }
                                }
                            }
                        )
                    }

                    items(
                        count = DisciplineRankRegistry.MILESTONE_RANKS.size,
                        key = { DisciplineRankRegistry.MILESTONE_RANKS[it].id }
                    ) { index ->
                        val rank = DisciplineRankRegistry.MILESTONE_RANKS[index]
                        val unlockedBadge = rankingState.unlockedBadges.firstOrNull { it.rank == rank }
                        val isNext = rankingState.nextRank == rank
                        val isLast = index == DisciplineRankRegistry.MILESTONE_RANKS.lastIndex
                        val prevUnlocked = index == 0 ||
                            rankingState.unlockedBadges.any { it.rank == DisciplineRankRegistry.MILESTONE_RANKS[index - 1] }

                        MilestoneJourneyNodeRow(
                            rank = rank,
                            isUnlocked = unlockedBadge != null,
                            unlockDateIso = unlockedBadge?.unlockDateIso,
                            isNextMilestone = isNext,
                            isCurrentHighest = rank == currentRank,
                            isFirst = index == 0,
                            isLast = isLast,
                            prevUnlocked = prevUnlocked,
                            totalGenuineDays = rankingState.totalGenuineQualifyingDays,
                            liteMode = resolved.liteMode,
                            reduceMotion = reduceMotion,
                            onInspect = {
                                haptics.buttonPress()
                                inspectedRankId = rank.id
                            }
                        )
                    }
                }

                RanksHubTab.VAULT -> {
                    // 5E: Dedicated Reward Vault
                    item {
                        EntitlementVaultSummaryStrip(
                            entitlementState = entitlementState,
                            onOpenPremiumPlans = {
                                haptics.buttonPress()
                                onOpenPremiumPlans()
                            }
                        )
                    }

                    // Active Temporary Edition Pass Banner
                    entitlementState.activeTemporaryEditionPass?.let { activePass ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.accentSoft,
                                border = BorderStroke(1.dp, colors.accentBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${activePass.grantedEdition.label.uppercase()} TRIAL ACTIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accent
                                    )
                                    Text(
                                        text = "Active until ${formatShortDate(activePass.expiresAtMillis)} · Automatically reverts to ${activePass.priorEdition.label} when finished.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Honest communication when verification authority is unavailable
                    val hasPendingOrClaimablePasses = readyToClaim.any {
                        it.definition.rewardType == RewardType.TEMPORARY_PREMIUM
                    } || pendingVerificationItems.isNotEmpty() || rewardsSnapshot.pendingVerificationCount > 0
                    if (!entitlementState.hasTrustedEntitlementAuthority && hasPendingOrClaimablePasses) {
                        item {
                            VerificationNoticeBanner(
                                message = "Premium billing verification is unavailable offline. Earned Premium passes stay safely saved without expiring, or you can claim a non-expiring cosmetic alternative where offered. Local 24h Edition Trials can be activated immediately."
                            )
                        }
                    }

                    // Pending Verification passes (surfaced cleanly in simple language)
                    if (pendingVerificationItems.isNotEmpty()) {
                        item {
                            VaultSectionHeader(
                                title = "Pending Verification",
                                subtitle = "Saved safely — your pass has not been spent and Premium is not active yet"
                            )
                        }
                        items(pendingVerificationItems.size, key = { "pending_${pendingVerificationItems[it].definition.rewardId}" }) { idx ->
                            VaultRewardCard(
                                item = pendingVerificationItems[idx],
                                currentGenuineDays = rankingState.totalGenuineQualifyingDays,
                                hasTrustedAuthority = entitlementState.hasTrustedEntitlementAuthority,
                                onActivateClick = {}
                            )
                        }
                    }

                    // 1. Ready to Claim
                    if (readyToClaim.isNotEmpty()) {
                        item {
                            VaultSectionHeader(
                                title = if (entitlementState.hasTrustedEntitlementAuthority) "Ready to Claim" else "Earned Passes (Saved)",
                                subtitle = if (entitlementState.hasTrustedEntitlementAuthority) {
                                    "${readyToClaim.size} milestone pass${if (readyToClaim.size == 1) "" else "es"}"
                                } else {
                                    "Preserved locally until verification is available"
                                }
                            )
                        }
                        items(readyToClaim.size, key = { "claim_${readyToClaim[it].definition.rewardId}" }) { idx ->
                            val item = readyToClaim[idx]
                            VaultRewardCard(
                                item = item,
                                currentGenuineDays = rankingState.totalGenuineQualifyingDays,
                                hasTrustedAuthority = entitlementState.hasTrustedEntitlementAuthority,
                                onActivateClick = {
                                    haptics.buttonPress()
                                    pendingClaimRewardId = item.definition.rewardId
                                },
                                onClaimAlternativeClick = {
                                    haptics.habitComplete()
                                    onClaimRewardWithAlternative(item.definition.rewardId, true)
                                }
                            )
                        }
                    }

                    // 2. Active
                    if (activeVault.isNotEmpty()) {
                        item {
                            VaultSectionHeader(
                                title = "Active",
                                subtitle = "Currently active reward passes"
                            )
                        }
                        items(activeVault.size, key = { "active_${activeVault[it].definition.rewardId}" }) { idx ->
                            VaultRewardCard(
                                item = activeVault[idx],
                                currentGenuineDays = rankingState.totalGenuineQualifyingDays,
                                hasTrustedAuthority = entitlementState.hasTrustedEntitlementAuthority,
                                onActivateClick = {}
                            )
                        }
                    }

                    // 3. Permanent Collectibles & Earned Alternative Cosmetics
                    val unlockedAltCosmetics = appSettings.unlockedAlternativeCosmeticIds.mapNotNull {
                        AlternativeRewardCatalog.findById(it)
                    }
                    if (permanentCollectibles.isNotEmpty() || unlockedAltCosmetics.isNotEmpty()) {
                        item {
                            VaultSectionHeader(
                                title = "Permanent Collectibles",
                                subtitle = "${permanentCollectibles.size + unlockedAltCosmetics.size} earned permanently"
                            )
                        }
                        if (unlockedAltCosmetics.isNotEmpty()) {
                            item {
                                ExecutingCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        unlockedAltCosmetics.forEachIndexed { idx, cos ->
                                            if (idx > 0) ExecutingHairlineDivider()
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = cos.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.textPrimary
                                                )
                                                Text(
                                                    text = cos.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(permanentCollectibles.size, key = { "perm_${permanentCollectibles[it].definition.rewardId}" }) { idx ->
                            VaultRewardCard(
                                item = permanentCollectibles[idx],
                                currentGenuineDays = rankingState.totalGenuineQualifyingDays,
                                hasTrustedAuthority = entitlementState.hasTrustedEntitlementAuthority,
                                onActivateClick = {},
                                onInspectBadge = { rank ->
                                    haptics.buttonPress()
                                    inspectedRankId = rank.id
                                }
                            )
                        }
                    }

                    // 4. Upcoming
                    if (upcomingRewards.isNotEmpty()) {
                        item {
                            VaultSectionHeader(
                                title = "Upcoming",
                                subtitle = "Unlocks automatically as genuine days accumulate"
                            )
                        }
                        items(upcomingRewards.size, key = { "up_${upcomingRewards[it].definition.rewardId}" }) { idx ->
                            VaultRewardCard(
                                item = upcomingRewards[idx],
                                currentGenuineDays = rankingState.totalGenuineQualifyingDays,
                                hasTrustedAuthority = entitlementState.hasTrustedEntitlementAuthority,
                                onActivateClick = {}
                            )
                        }
                    }

                    // 5. Reward History
                    if (historyItems.isNotEmpty()) {
                        item {
                            VaultSectionHeader(
                                title = "Reward History",
                                subtitle = "${historyItems.size} recorded milestones & passes"
                            )
                        }
                        item {
                            ExecutingCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    historyItems.forEachIndexed { idx, item ->
                                        if (idx > 0) ExecutingHairlineDivider()
                                        RewardHistoryRow(item = item)
                                    }
                                }
                            }
                        }
                    }
                }

                RanksHubTab.BADGES -> {
                    // 5F: Collectible Badge Showcase
                    item {
                        FeaturedBadgeStatusStrip(
                            highestRank = currentRank,
                            featuredBadgeRank = featuredBadgeRank,
                            liteMode = resolved.liteMode,
                            onResetFeatured = {
                                haptics.buttonPress()
                                onSelectFeaturedBadge(null)
                            }
                        )
                    }

                    item {
                        MaxAuraShowcaseCard(
                            unlocked = hasMaxAuraUnlocked,
                            maxAuraEnabled = maxAuraEnabled,
                            totalGenuineDays = rankingState.totalGenuineQualifyingDays,
                            liteMode = resolved.liteMode,
                            reduceMotion = reduceMotion,
                            onToggleMaxAura = { enabled ->
                                haptics.buttonPress()
                                onToggleMaxAura(enabled)
                            }
                        )
                    }

                    // 2-column grid of all 8 collectible rank emblems
                    val pairs = DisciplineRankRegistry.MILESTONE_RANKS.chunked(2)
                    items(pairs.size, key = { "badge_row_$it" }) { rowIdx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pairs[rowIdx].forEach { rank ->
                                val unlockedBadge = rankingState.unlockedBadges.firstOrNull { it.rank == rank }
                                val isFeatured = featuredBadgeRank == rank
                                CollectibleBadgeTile(
                                    rank = rank,
                                    isUnlocked = unlockedBadge != null,
                                    unlockDateIso = unlockedBadge?.unlockDateIso,
                                    isFeatured = isFeatured,
                                    maxAuraActive = isMaxAuraActive,
                                    liteMode = resolved.liteMode,
                                    reduceMotion = reduceMotion,
                                    onInspect = {
                                        haptics.buttonPress()
                                        inspectedRankId = rank.id
                                    },
                                    onEquipToggle = {
                                        haptics.buttonPress()
                                        onSelectFeaturedBadge(if (isFeatured) null else rank)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            if (pairs[rowIdx].size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeader("Program & Challenge Badges")
                    }

                    val programPairs = programBadges.chunked(2)
                    items(programPairs.size, key = { "prog_badge_row_$it" }) { rowIdx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            programPairs[rowIdx].forEach { item ->
                                ProgramBadgeTile(
                                    badge = item,
                                    onClick = {
                                        haptics.buttonPress()
                                        inspectedProgramBadgeId = item.spec.badgeId
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            if (programPairs[rowIdx].size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedProgramBadge?.let { badge ->
        val ctx = LocalContext.current
        ModalBottomSheet(
            onDismissRequest = { inspectedProgramBadgeId = null },
            containerColor = colors.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProgramCompletionBadgeCanvas(
                    spec = badge.spec,
                    unlocked = badge.isUnlocked,
                    modifier = Modifier.size(116.dp)
                )
                Text(
                    text = badge.spec.categoryLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (badge.isUnlocked) Color(badge.spec.primaryHex) else colors.textTertiary
                )
                Text(
                    text = badge.spec.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = badge.spec.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (badge.isUnlocked) {
                        "Unlocked ${badge.unlockedDateIso ?: ""} · Cosmetic completion badge (separate from Discipline Ranks)"
                    } else {
                        "Locked · Finish every day of this Guided Program or 7-Day Book Challenge to unlock."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                if (badge.isUnlocked) {
                    Button(
                        onClick = { shareProgramBadgeCard(ctx, badge.spec, badge.unlockedDateIso) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Achievement Badge")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Immersive Badge Detail Inspection Modal Sheet
    inspectedRank?.let { rank ->
        val unlockedInfo = rankingState.unlockedBadges.firstOrNull { it.rank == rank }
        val isUnlocked = unlockedInfo != null
        val isFeatured = featuredBadgeRank == rank
        val attachedRewards = RewardRegistry.rewardsForMilestone(rank.id)
        val palette = DisciplineBadgePalette.colorsFor(rank)
        val motionPolicy = ExecutingTheme.motionPolicy
        val allowInspectorMotion = !reduceMotion && !motionPolicy.isOff && !resolved.liteMode

        var rawDragTilt by remember(rank.id) { mutableStateOf(Offset.Zero) }
        val animatedTilt by animateOffsetAsState(
            targetValue = if (allowInspectorMotion) rawDragTilt else Offset.Zero,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "inspectorTilt"
        )
        val rawProgress = (rankingState.totalGenuineQualifyingDays.toFloat() / rank.requiredDays.coerceAtLeast(1)).coerceIn(0f, 1f)
        var progressEntered by remember(rank.id) { mutableStateOf(reduceMotion || motionPolicy.isOff) }
        LaunchedEffect(rank.id) { progressEntered = true }
        val animatedProgress by animateFloatAsState(
            targetValue = if (progressEntered) rawProgress else 0f,
            animationSpec = tween(durationMillis = if (reduceMotion || motionPolicy.isOff) 0 else 580, easing = FastOutSlowInEasing),
            label = "inspectorProgress"
        )

        val remainingDays = (rank.requiredDays - rankingState.totalGenuineQualifyingDays).coerceAtLeast(0)
        val stageTopBg = if (colors.isDark) Color(0xFF0A0F1C) else Color(0xFF0F172A)
        val stageTint = if (rank == DisciplineRank.THE_EXECUTOR) {
            Color(0xFF450A0A).copy(alpha = 0.55f)
        } else {
            palette.secondary.copy(alpha = 0.55f)
        }

        ModalBottomSheet(
            onDismissRequest = { inspectedRankId = null },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Emblem Stage (full-colour original artwork; static illumination + small lock when locked)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.primary.copy(alpha = if (isUnlocked) 0.28f else 0.14f),
                                    stageTint,
                                    stageTopBg
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = palette.primary.copy(alpha = if (isUnlocked) 0.55f else 0.28f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .pointerInput(rank.id, allowInspectorMotion) {
                            if (!allowInspectorMotion) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = { rawDragTilt = Offset.Zero },
                                onDragCancel = { rawDragTilt = Offset.Zero },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    rawDragTilt = Offset(
                                        x = (rawDragTilt.x + dragAmount / 140f).coerceIn(-1f, 1f),
                                        y = 0f
                                    )
                                }
                            )
                        }
                        .padding(vertical = 20.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emblemSize = when {
                        maxWidth < 310.dp -> 212.dp
                        maxWidth < 360.dp -> 228.dp
                        else -> 244.dp
                    }
                    DisciplineRankBadge(
                        rank = rank,
                        size = emblemSize,
                        unlocked = isUnlocked,
                        liteMode = resolved.liteMode,
                        reduceMotion = reduceMotion,
                        showMaxAuraEffect = isMaxAuraActive && rank.hasExclusiveAura,
                        showLockIndicator = !isUnlocked,
                        detailTier = BadgeDetailTier.INSPECTOR,
                        previewAuraOverride = false,
                        tiltOffset = animatedTilt
                    )
                }

                // Minimal Rank Heading
                Text(
                    text = "${rank.romanNumeral} · ${rank.title}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                // Days & Progress
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, if (isUnlocked) palette.primary.copy(alpha = 0.45f) else colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isUnlocked) {
                                    "Unlocked ${unlockedInfo?.unlockDateIso.orEmpty()}"
                                } else {
                                    "${rankingState.totalGenuineQualifyingDays} / ${rank.requiredDays} days"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isUnlocked) {
                                    "${rank.requiredDays}d"
                                } else {
                                    "$remainingDays days left"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (isUnlocked) 1f else animatedProgress },
                            color = palette.primary,
                            trackColor = colors.borderSubtle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }

                if (attachedRewards.isNotEmpty()) {
                    val rewardItemsById = remember(rewardsSnapshot.items) {
                        rewardsSnapshot.items.associateBy { it.definition.rewardId }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "REWARDS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = colors.textSecondary
                            )
                            attachedRewards.forEach { def ->
                                val itemStatus = rewardItemsById[def.rewardId]?.record?.status
                                val rewardEarned = isUnlocked && (
                                    itemStatus == null ||
                                        itemStatus in setOf(
                                            RewardLifecycleStatus.EARNED,
                                            RewardLifecycleStatus.CLAIMABLE,
                                            RewardLifecycleStatus.ACTIVE,
                                            RewardLifecycleStatus.COMPLETED
                                        )
                                )
                                val comingSoonReward = def.rewardType == RewardType.TEMPORARY_PREMIUM &&
                                    (!isUnlocked || itemStatus == RewardLifecycleStatus.PENDING_VERIFICATION)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (rewardEarned) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                        contentDescription = if (rewardEarned) "Unlocked" else "Locked",
                                        tint = if (rewardEarned) colors.success else colors.textTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (comingSoonReward) "${def.title} · Coming soon" else def.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = if (rewardEarned) colors.textPrimary else colors.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isUnlocked) {
                        OutlinedButton(
                            onClick = {
                                haptics.buttonPress()
                                onSelectFeaturedBadge(if (isFeatured) null else rank)
                                inspectedRankId = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isFeatured) "Unequip" else "Equip")
                        }
                        Button(
                            onClick = {
                                haptics.buttonPress()
                                inspectedRankId = null
                                shareModalRankId = rank.id
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { inspectedRankId = null },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }

    // 5E: Explicit Manual Activation Confirmation Dialog for Temporary Passes
    pendingClaimConfirmation?.let { item ->
        val def = item.definition
        val isTempEdition = def.rewardType == RewardType.TEMPORARY_EDITION
        val altCosmetic = def.alternativeCosmeticId?.let { AlternativeRewardCatalog.findById(it) }
        val durationLabel = if (def.durationHours > 0 && def.durationHours != def.durationDays * 24) {
            "${def.durationHours} consecutive hours"
        } else {
            "${def.durationDays} consecutive days"
        }
        val grantLabel = when {
            isTempEdition -> "${def.grantedEdition?.label ?: "Special"} Edition"
            def.entitlementTier == AccessTier.PREMIUM_LITE -> "Premium Lite"
            def.entitlementTier == AccessTier.FULL_PREMIUM -> "Full Premium"
            else -> "Reward Pass"
        }
        AlertDialog(
            onDismissRequest = { pendingClaimRewardId = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Activate ${def.title}?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isTempEdition) {
                            "Activating this milestone reward locally unlocks $grantLabel for $durationLabel."
                        } else {
                            "Activating this milestone reward grants $grantLabel for $durationLabel."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (isTempEdition) {
                            "• One-time manual activation (duplicate claims prevented).\n• Switches immediately to $grantLabel and restores your previous edition when expired."
                        } else {
                            "• One-time manual activation (duplicate claims prevented).\n• Automatically expires after $durationLabel.\n• If verification is offline or unavailable, your pass stays safely saved without being spent or falsely activating Premium."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    if (!isTempEdition && altCosmetic != null) {
                        Text(
                            text = "Cosmetic alternative: ${altCosmetic.title} — ${altCosmetic.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accent
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.habitComplete()
                        val rewardId = def.rewardId
                        pendingClaimRewardId = null
                        onClaimRewardWithAlternative(rewardId, false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(if (isTempEdition) "Activate Trial" else "Activate Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isTempEdition && altCosmetic != null && !entitlementState.hasTrustedEntitlementAuthority) {
                        TextButton(
                            onClick = {
                                haptics.habitComplete()
                                val rewardId = def.rewardId
                                pendingClaimRewardId = null
                                onClaimRewardWithAlternative(rewardId, true)
                            }
                        ) {
                            Text("Claim Cosmetic", color = colors.accent)
                        }
                    }
                    TextButton(onClick = { pendingClaimRewardId = null }) {
                        Text("Keep for Later", color = colors.textSecondary)
                    }
                }
            }
        )
    }

    // 5H: Optional Privacy-Safe Local PNG Share Sheet Preview (only unlocked badges)
    shareModalRank?.let { targetRank ->
        val unlockedDateIso = rankingState.unlockedBadges
            .firstOrNull { it.rank == targetRank }
            ?.unlockDateIso
        AchievementSharePreviewSheet(
            rank = targetRank,
            unlockedDateIso = unlockedDateIso,
            activeEdition = activeEdition,
            executionStreak = executionStreak,
            rankingState = rankingState,
            hasMaxAura = isMaxAuraActive,
            onDismiss = { shareModalRankId = null }
        )
    }
}

@Composable
private fun VaultSectionHeader(
    title: String,
    subtitle: String
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun RankHeroCard(
    executionStreak: ExecutionStreakSummary,
    rankingState: DisciplineRankingState,
    hasMaxAura: Boolean,
    featuredBadgeRank: DisciplineRank?,
    nextRewardPreview: String?,
    liteMode: Boolean,
    reduceMotion: Boolean,
    onOpenStreakDetails: () -> Unit,
    onShareCard: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val currentRank = rankingState.highestEarnedRank
    val badgeColors = DisciplineBadgePalette.colorsFor(currentRank)
    val heroTint = if (currentRank == DisciplineRank.UNRANKED) {
        colors.surface
    } else {
        badgeColors.secondary.copy(alpha = if (colors.isDark) 0.34f else 0.14f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(
            width = if (hasMaxAura) 1.4.dp else 1.dp,
            color = if (hasMaxAura) badgeColors.highlight.copy(alpha = 0.72f) else colors.borderSubtle
        ),
        shadowElevation = if (liteMode) 0.dp else 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(heroTint, colors.surface)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DisciplineRankBadge(
                rank = currentRank,
                size = 144.dp,
                unlocked = currentRank != DisciplineRank.UNRANKED,
                liteMode = liteMode,
                reduceMotion = reduceMotion,
                showMaxAuraEffect = hasMaxAura && currentRank.hasExclusiveAura,
                showLockIndicator = false
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (currentRank == DisciplineRank.UNRANKED) {
                        "CURRENT RANK"
                    } else {
                        "RANK ${currentRank.romanNumeral}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    ),
                    color = badgeColors.primary
                )
                Text(
                    text = currentRank.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (currentRank == DisciplineRank.UNRANKED) {
                        "7 genuine days for Initiate"
                    } else {
                        "${currentRank.requiredDays}d milestone"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (featuredBadgeRank != null && featuredBadgeRank != currentRank) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DisciplineRankBadge(
                                rank = featuredBadgeRank,
                                size = 18.dp,
                                unlocked = true,
                                liteMode = true
                            )
                            Text(
                                text = "Featured: ${featuredBadgeRank.title}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Core 3 Metrics: Execution Streak, Best Genuine Streak, Genuine Qualifying Days
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatBox(
                    label = "Current Streak",
                    value = "${executionStreak.currentExecutionStreak}d",
                    modifier = Modifier.weight(1f)
                )
                HeroStatBox(
                    label = "Best Genuine",
                    value = "${rankingState.longestGenuineStreak}d",
                    modifier = Modifier.weight(1f)
                )
                HeroStatBox(
                    label = "Genuine Days",
                    value = "${rankingState.totalGenuineQualifyingDays}d",
                    modifier = Modifier.weight(1f)
                )
            }

            // Next Milestone Progress + Upcoming Reward
            val next = rankingState.nextRank
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (next != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Next: ${next.romanNumeral} · ${next.title} (${next.requiredDays}d)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${rankingState.daysRemainingToNextRank}d left",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { rankingState.progressToNextRank.coerceIn(0f, 1f) },
                            color = badgeColors.primary,
                            trackColor = colors.borderSubtle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        if (!nextRewardPreview.isNullOrBlank()) {
                            Text(
                                text = "Upcoming reward: $nextRewardPreview",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = "All 8 Discipline Milestones Unlocked",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = badgeColors.primary
                        )
                        Text(
                            text = "You hold The Executor title and exclusive Max Aura status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Hero Action Row: Streak Details & Share Achievement Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenStreakDetails,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Streak Details", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onShareCard,
                    enabled = currentRank != DisciplineRank.UNRANKED,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (currentRank == DisciplineRank.UNRANKED) Icons.Rounded.Lock else Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentRank == DisciplineRank.UNRANKED) "Earn 7d to Share" else "Share Card",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RanksHubTabBar(
    activeTab: RanksHubTab,
    claimableCount: Int,
    onSelectTab: (RanksHubTab) -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RanksHubTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) colors.surface else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, colors.borderSubtle) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { onSelectTab(tab) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) colors.textPrimary else colors.textSecondary
                        )
                        if (tab == RanksHubTab.VAULT && claimableCount > 0) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF59E0B))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneJourneyHeader(
    rankingState: DisciplineRankingState,
    onJumpToCurrent: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Milestone Journey",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = when {
                    rankingState.totalGenuineQualifyingDays == 0 ->
                        "7 genuine days for Initiate"
                    rankingState.nextRank == null ->
                        "All 8 ranks unlocked"
                    else ->
                        "${rankingState.unlockedBadges.size}/8 unlocked"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button) { onJumpToCurrent() }
        ) {
            Text(
                text = if (rankingState.nextRank != null) "Next Milestone" else "Current Rank",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun MilestoneJourneyNodeRow(
    rank: DisciplineRank,
    isUnlocked: Boolean,
    unlockDateIso: String?,
    isNextMilestone: Boolean,
    isCurrentHighest: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    prevUnlocked: Boolean,
    totalGenuineDays: Int,
    liteMode: Boolean,
    reduceMotion: Boolean,
    onInspect: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val badgeColors = DisciplineBadgePalette.colorsFor(rank)
    val remainingDays = (rank.requiredDays - totalGenuineDays).coerceAtLeast(0)
    val nodeProgress = (totalGenuineDays.toFloat() / rank.requiredDays.coerceAtLeast(1)).coerceIn(0f, 1f)
    val cardTopTint = badgeColors.secondary.copy(
        alpha = when {
            isCurrentHighest || isNextMilestone -> if (colors.isDark) 0.28f else 0.11f
            isUnlocked -> if (colors.isDark) 0.18f else 0.07f
            else -> if (colors.isDark) 0.10f else 0.04f
        }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Connected vertical timeline rail
        Column(
            modifier = Modifier.width(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(34.dp)
                    .background(
                        when {
                            isFirst -> Color.Transparent
                            prevUnlocked && isUnlocked -> badgeColors.primary
                            prevUnlocked && isNextMilestone -> badgeColors.primary.copy(alpha = 0.65f)
                            else -> colors.borderSubtle
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isUnlocked -> badgeColors.primary
                            isNextMilestone -> colors.accent
                            else -> colors.surfaceElevated
                        }
                    )
                    .border(
                        width = 2.dp,
                        color = when {
                            isUnlocked -> badgeColors.highlight
                            isNextMilestone -> colors.accent
                            else -> badgeColors.primary.copy(alpha = 0.45f)
                        },
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(34.dp)
                    .background(
                        when {
                            isLast -> Color.Transparent
                            isUnlocked -> badgeColors.primary.copy(alpha = 0.70f)
                            else -> colors.borderSubtle
                        }
                    )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = BorderStroke(
                width = if (isNextMilestone || isCurrentHighest) 1.5.dp else 1.dp,
                color = when {
                    isNextMilestone -> colors.accent
                    isCurrentHighest -> badgeColors.primary
                    isUnlocked -> badgeColors.primary.copy(alpha = 0.50f)
                    else -> badgeColors.primary.copy(alpha = 0.22f)
                }
            ),
            shadowElevation = if (liteMode) 0.dp else 1.dp,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onInspect
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(cardTopTint, colors.surface)
                        )
                    )
            ) {
                val badgeShowcaseSize = if (maxWidth < 310.dp) 76.dp else 86.dp
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DisciplineRankBadge(
                        rank = rank,
                        size = badgeShowcaseSize,
                        unlocked = isUnlocked,
                        liteMode = liteMode,
                        reduceMotion = reduceMotion,
                        showMaxAuraEffect = isUnlocked && rank.hasExclusiveAura
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${rank.romanNumeral} · ${rank.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isNextMilestone) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "NEXT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = colors.accent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (isCurrentHighest) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeColors.primary.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "CURRENT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = badgeColors.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (isUnlocked) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeColors.primary.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "EARNED",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = badgeColors.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = rank.badgeTitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isNextMilestone) {
                            LinearProgressIndicator(
                                progress = { nodeProgress },
                                color = badgeColors.primary,
                                trackColor = colors.borderSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }

                        Text(
                            text = when {
                                isUnlocked -> "${rank.requiredDays}d milestone · ${unlockDateIso.orEmpty()}"
                                else -> "Requires ${rank.requiredDays} genuine days · $remainingDays left"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isUnlocked) badgeColors.primary else colors.textSecondary
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Inspect milestone",
                        tint = colors.textTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun EntitlementVaultSummaryStrip(
    entitlementState: EntitlementState,
    onOpenPremiumPlans: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Access Tier: ${entitlementState.effectiveTier.displayName}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = if (entitlementState.effectiveTier == AccessTier.FREE) {
                        "Milestone passes activate here when earned."
                    } else {
                        "Active entitlement verified on this device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            TextButton(onClick = onOpenPremiumPlans) {
                Text("Plans", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VerificationNoticeBanner(message: String) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (colors.isDark) Color(0xFF2D210B) else Color(0xFFFEF3C7),
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun VaultRewardCard(
    item: ResolvedRewardItem,
    currentGenuineDays: Int,
    hasTrustedAuthority: Boolean,
    onActivateClick: () -> Unit,
    onInspectBadge: ((DisciplineRank) -> Unit)? = null,
    onClaimAlternativeClick: (() -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    val def = item.definition
    val status = item.record.status
    val relatedRank = def.relatedRank ?: DisciplineRank.UNRANKED
    val badgeColors = DisciplineBadgePalette.colorsFor(relatedRank)
    val isLocalTempEdition = def.rewardType == RewardType.TEMPORARY_EDITION
    val canActivateNow = status == RewardLifecycleStatus.CLAIMABLE && (isLocalTempEdition || hasTrustedAuthority)
    val altCosmetic = def.alternativeCosmeticId?.let { AlternativeRewardCatalog.findById(it) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (canActivateNow) Color(0xFFF59E0B).copy(alpha = 0.7f) else colors.borderSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .let { mod ->
                if (onInspectBadge != null && def.rewardType == RewardType.BADGE && def.relatedRank != null) {
                    mod.clip(RoundedCornerShape(18.dp)).clickable { onInspectBadge(def.relatedRank) }
                } else {
                    mod
                }
            }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DisciplineRankBadge(
                    rank = relatedRank,
                    size = 44.dp,
                    unlocked = status != RewardLifecycleStatus.LOCKED,
                    liteMode = ExecutingTheme.resolved.liteMode,
                    showMaxAuraEffect = def.rewardType == RewardType.PERMANENT_COSMETIC &&
                        status == RewardLifecycleStatus.COMPLETED
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = def.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = def.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val durationShort = if (def.durationHours > 0 && def.durationHours != def.durationDays * 24) {
                    "${def.durationHours}h trial"
                } else {
                    "${def.durationDays}-day pass"
                }
                val statusText = when (status) {
                    RewardLifecycleStatus.CLAIMABLE -> if (isLocalTempEdition || hasTrustedAuthority) {
                        "Ready · $durationShort"
                    } else {
                        "Saved locally · Verification unavailable offline"
                    }
                    RewardLifecycleStatus.EARNED -> "Preserved while higher tier active"
                    RewardLifecycleStatus.ACTIVE -> {
                        val exp = item.record.expiresAtMillis?.let { formatShortDate(it) } ?: "Active"
                        "Active until $exp"
                    }
                    RewardLifecycleStatus.COMPLETED -> "Unlocked · ${def.requiredDays}d milestone"
                    RewardLifecycleStatus.LOCKED -> {
                        val left = (def.requiredDays - currentGenuineDays).coerceAtLeast(0)
                        "$left genuine days remaining"
                    }
                    RewardLifecycleStatus.PENDING_VERIFICATION ->
                        "Saved safely · Pending verification (not spent, Premium inactive)"
                    RewardLifecycleStatus.EXPIRED -> "Expired"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (status == RewardLifecycleStatus.ACTIVE || status == RewardLifecycleStatus.COMPLETED) {
                        badgeColors.primary
                    } else {
                        colors.textSecondary
                    },
                    modifier = Modifier.weight(1f)
                )

                if (canActivateNow) {
                    Button(
                        onClick = onActivateClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color(0xFF0B0E14)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(if (isLocalTempEdition) "Activate Trial" else "Activate Pass", fontWeight = FontWeight.Bold)
                    }
                } else if (status == RewardLifecycleStatus.CLAIMABLE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (altCosmetic != null && onClaimAlternativeClick != null) {
                            OutlinedButton(
                                onClick = onClaimAlternativeClick,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Cosmetic Alt", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Text(
                                text = "Offline",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textTertiary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardHistoryRow(item: ResolvedRewardItem) {
    val colors = ExecutingTheme.colors
    val statusLabel = when (item.record.status) {
        RewardLifecycleStatus.COMPLETED -> "Earned"
        RewardLifecycleStatus.ACTIVE -> "Active"
        RewardLifecycleStatus.PENDING_VERIFICATION -> "Pending Verification"
        RewardLifecycleStatus.EXPIRED -> "Expired"
        else -> item.record.status.name
    }
    val verLabel = when (item.record.verificationStatus) {
        RewardVerificationStatus.UNVERIFIED -> " · Local"
        RewardVerificationStatus.PENDING_SERVER_VERIFICATION -> " · Verifying"
        RewardVerificationStatus.TRUSTED_VERIFIED -> " · Verified"
        RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED -> " · Local Trial"
        RewardVerificationStatus.REJECTED -> " · Rejected"
    }
    val dateText = (item.record.claimedAtMillis ?: item.record.earnedAtMillis)
        ?.let { formatShortDate(it) }
        ?: "—"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.definition.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = "${item.definition.requiredDays}D Milestone · $dateText$verLabel",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.borderSubtle)
        ) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun FeaturedBadgeStatusStrip(
    highestRank: DisciplineRank,
    featuredBadgeRank: DisciplineRank?,
    liteMode: Boolean,
    onResetFeatured: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val displayFeatured = featuredBadgeRank ?: highestRank
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisciplineRankBadge(
                rank = displayFeatured,
                size = 44.dp,
                unlocked = displayFeatured != DisciplineRank.UNRANKED,
                liteMode = liteMode
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Actual Highest Rank: ${highestRank.title}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = if (featuredBadgeRank != null) {
                        "Featured on Home badge: ${featuredBadgeRank.title}"
                    } else {
                        "Featured badge follows your highest earned rank"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            if (featuredBadgeRank != null) {
                TextButton(onClick = onResetFeatured) {
                    Text("Reset", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MaxAuraShowcaseCard(
    unlocked: Boolean,
    maxAuraEnabled: Boolean,
    totalGenuineDays: Int,
    liteMode: Boolean,
    reduceMotion: Boolean,
    onToggleMaxAura: (Boolean) -> Unit
) {
    val executorColors = DisciplineBadgePalette.colorsFor(DisciplineRank.THE_EXECUTOR)
    val auraVisible = unlocked && maxAuraEnabled
    val progress = (totalGenuineDays.toFloat() / 365f).coerceIn(0f, 1f)
    val remaining = (365 - totalGenuineDays).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF090B11),
        border = BorderStroke(
            width = if (auraVisible) 1.5.dp else 1.1.dp,
            color = if (auraVisible) executorColors.primary.copy(alpha = 0.85f) else Color(0xFF3A1A1E)
        ),
        shadowElevation = if (liteMode) 0.dp else 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF450A0A).copy(alpha = if (auraVisible) 0.55f else 0.34f),
                            Color(0xFF1E1308).copy(alpha = 0.38f),
                            Color(0xFF090B11)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DisciplineRankBadge(
                    rank = DisciplineRank.THE_EXECUTOR,
                    size = 92.dp,
                    unlocked = unlocked,
                    liteMode = liteMode,
                    reduceMotion = reduceMotion,
                    showMaxAuraEffect = auraVisible,
                    detailTier = BadgeDetailTier.HERO
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "VIII · THE EXECUTOR",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = Color(0xFFFBBF24)
                        )
                    }
                    Text(
                        text = "365-Day Celestial Max Aura",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFF8FAFC)
                    )
                    Text(
                        text = when {
                            auraVisible ->
                                "Active · Rotating golden halo, crimson core pulse & orbital particles on your equipped crest."
                            unlocked ->
                                "Unlocked & paused · Re-enable your celestial Executor aura anytime below."
                            else ->
                                "Twin golden dragons & burning crimson core. Reach 365 genuine days ($remaining left)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }

            if (!unlocked) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$totalGenuineDays / 365 genuine days",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFDE68A)
                        )
                        Text(
                            text = "${(progress * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFEF4444)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = Color(0xFFFBBF24),
                        trackColor = Color(0xFF262D3B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Max Aura",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFF8FAFC)
                        )
                        Text(
                            text = "Respects Executing Motion Policy & Lite Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Switch(
                        checked = maxAuraEnabled,
                        onCheckedChange = onToggleMaxAura
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectibleBadgeTile(
    rank: DisciplineRank,
    isUnlocked: Boolean,
    unlockDateIso: String?,
    isFeatured: Boolean,
    maxAuraActive: Boolean,
    liteMode: Boolean,
    reduceMotion: Boolean,
    onInspect: () -> Unit,
    onEquipToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val badgeColors = DisciplineBadgePalette.colorsFor(rank)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(
            width = if (isFeatured) 1.6.dp else 1.dp,
            color = when {
                isFeatured -> badgeColors.primary
                isUnlocked -> badgeColors.primary.copy(alpha = 0.56f)
                else -> badgeColors.primary.copy(alpha = 0.24f)
            }
        ),
        shadowElevation = if (liteMode) 0.dp else 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onInspect)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            badgeColors.secondary.copy(
                                alpha = when {
                                    isUnlocked && colors.isDark -> 0.28f
                                    isUnlocked -> 0.11f
                                    colors.isDark -> 0.14f
                                    else -> 0.05f
                                }
                            ),
                            colors.surface
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Text(
                            text = "${rank.requiredDays}d",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = badgeColors.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    when {
                        isFeatured -> Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Equipped badge",
                            tint = badgeColors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        !isUnlocked -> Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = colors.textTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                        else -> Spacer(modifier = Modifier.size(15.dp))
                    }
                }

                DisciplineRankBadge(
                    rank = rank,
                    size = 104.dp,
                    unlocked = isUnlocked,
                    liteMode = liteMode,
                    reduceMotion = reduceMotion,
                    showMaxAuraEffect = isUnlocked && maxAuraActive && rank.hasExclusiveAura,
                    showLockIndicator = !isUnlocked
                )

                Text(
                    text = "${rank.romanNumeral} · ${rank.title}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isUnlocked) {
                        unlockDateIso.orEmpty().ifBlank { "Unlocked" }
                    } else {
                        "${rank.requiredDays}d genuine streak"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isUnlocked) {
                    OutlinedButton(
                        onClick = onEquipToggle,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, if (isFeatured) badgeColors.primary else colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isFeatured) "Equipped" else "Equip",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isFeatured) badgeColors.primary else colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AchievementSharePreviewSheet(
    rank: DisciplineRank,
    unlockedDateIso: String?,
    activeEdition: AppEdition,
    executionStreak: ExecutionStreakSummary,
    rankingState: DisciplineRankingState,
    hasMaxAura: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()

    var format by rememberSaveable { mutableStateOf(ShareCardFormat.STORY) }
    var includeNumbers by rememberSaveable { mutableStateOf(true) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }

    val cardData = remember(rank, unlockedDateIso, activeEdition, executionStreak, rankingState, hasMaxAura, includeNumbers) {
        AchievementShareCardData(
            rank = rank,
            currentStreakDays = executionStreak.currentExecutionStreak,
            genuineQualifyingDays = rankingState.totalGenuineQualifyingDays,
            bestGenuineStreakDays = rankingState.longestGenuineStreak,
            showMaxAura = hasMaxAura,
            includeStreakNumbers = includeNumbers,
            unlockedDateIso = unlockedDateIso,
            edition = activeEdition
        )
    }

    LaunchedEffect(cardData, format) {
        val bmp = withContext(Dispatchers.Default) {
            AchievementShareCardGenerator.renderBitmap(
                data = cardData,
                format = format,
                scaleDivisor = 2,
                context = context
            )
        }
        previewBitmap = bmp
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Share Achievement Card",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "Generated locally as a privacy-safe PNG (${format.dimensionsLabel}). Habit titles, tasks, and notes are never included.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            // Format Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShareCardFormat.entries.forEach { fmt ->
                    val selected = fmt == format
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.accent.copy(alpha = 0.16f) else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.RadioButton) {
                                haptics.buttonPress()
                                format = fmt
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = fmt.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) colors.accent else colors.textPrimary
                            )
                            Text(
                                text = fmt.dimensionsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Include numeric streak summary",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Switch(
                    checked = includeNumbers,
                    onCheckedChange = {
                        haptics.buttonPress()
                        includeNumbers = it
                    }
                )
            }

            // Card Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Preview of ${rank.title} share card",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(format.widthPx.toFloat() / format.heightPx.toFloat())
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                    )
                }
            }

            Button(
                onClick = {
                    if (isSharing) return@Button
                    isSharing = true
                    haptics.buttonPress()
                    scope.launch {
                        runCatching {
                            val uri = withContext(Dispatchers.IO) {
                                AchievementShareCardGenerator.generatePngShareUri(
                                    context = context,
                                    data = cardData,
                                    format = format
                                )
                            }
                            AppLockManager.suppressNextRelockForSystemActivity()
                            runCatching {
                                context.startActivity(
                                    AchievementShareCardGenerator.buildSystemShareIntent(uri, rank)
                                )
                            }.onFailure {
                                AppLockManager.clearSuppressRelock()
                            }
                        }
                        isSharing = false
                    }
                },
                enabled = !isSharing,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSharing) "Preparing PNG..." else "Share PNG Card",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ProgramBadgeTile(
    badge: EarnedProgramBadge,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val primary = Color(badge.spec.primaryHex)
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.lg),
        color = if (badge.isUnlocked) primary.copy(alpha = 0.08f) else colors.surfaceRecessed,
        border = BorderStroke(
            width = if (badge.isUnlocked) 1.4.dp else 1.dp,
            color = if (badge.isUnlocked) primary.copy(alpha = 0.55f) else colors.borderSubtle
        ),
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.lg))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProgramCompletionBadgeCanvas(
                spec = badge.spec,
                unlocked = badge.isUnlocked,
                modifier = Modifier.size(60.dp)
            )
            Text(
                text = badge.spec.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (badge.isUnlocked) colors.textPrimary else colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (badge.isUnlocked) {
                    badge.unlockedDateIso?.let { "Unlocked · $it" } ?: "Unlocked"
                } else {
                    badge.spec.categoryLabel
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (badge.isUnlocked) primary else colors.textTertiary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatShortDate(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
}

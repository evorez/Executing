package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AlternativeRewardCatalog
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankRegistry
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ProgramCompletionBadges
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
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
import kotlinx.coroutines.launch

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
    rewardLedgerEntries: List<RewardLedgerEntryEntity> = emptyList(),
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit = {},
    onClaimRewardWithAlternative: (String, Boolean) -> Unit = { id, _ -> onClaimReward(id) }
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
                        Text(stringResource(R.string.ui_create_execution_flex_card))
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
                    item(key = "gamification_controls_card") {
                        GamificationControlsAndHistoryCard(
                            settings = appSettings,
                            ledgerEntries = rewardLedgerEntries,
                            todayIso = today.toString(),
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
                                        val listItemIndex = 4 + idxInMilestones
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
        ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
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
                        Text(stringResource(R.string.ui_share_achievement_badge))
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

        ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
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
                            Text(stringResource(R.string.ui_rewards),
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
                            Text(stringResource(R.string.ui_share), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { inspectedRankId = null },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.a11y_close))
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
                            Text(stringResource(R.string.ui_claim_cosmetic), color = colors.accent)
                        }
                    }
                    TextButton(onClick = { pendingClaimRewardId = null }) {
                        Text(stringResource(R.string.ui_keep_for_later), color = colors.textSecondary)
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

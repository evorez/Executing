package com.evorez.executing.ui.rewards

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.evorez.executing.domain.rewards.MilestoneBadgeStatus
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetCatalog
import com.evorez.executing.domain.rewards.PetRewardsSnapshot
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalTime

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RewardsScreen(
    snapshot: PetRewardsSnapshot,
    showHomeMiniPet: Boolean,
    onBack: () -> Unit,
    onClaimBadge: (Int) -> Unit,
    onClaimCatchup: () -> Unit,
    onMarkEvolutionSeen: (PetStage) -> Unit,
    onRenamePet: (String) -> Unit,
    onSelectSpecies: (PetSpeciesId) -> Unit,
    onToggleAccessory: (PetAccessoryId) -> Unit,
    onToggleHomeMiniPet: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current

    val hour = remember { LocalTime.now().hour }
    val isNight = hour >= 22 || hour < 6

    val petController = rememberPetAnimationController(
        isVisibleOnScreen = true,
        reducedMotion = reducedMotion,
        isNight = isNight,
        isBrokenStreak = snapshot.isStreakBrokenSleep
    )
    val previewController = rememberPetAnimationController(
        isVisibleOnScreen = true,
        reducedMotion = reducedMotion,
        isNight = false,
        isBrokenStreak = false
    )

    // Trigger one-time 3s evolution sequence when a new stage is reached
    LaunchedEffect(snapshot.pendingEvolutionTargetStage) {
        val target = snapshot.pendingEvolutionTargetStage
        if (target != null) {
            petController.triggerEvolution(target)
            onMarkEvolutionSeen(target)
        }
    }

    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var show3DInspectDialog by rememberSaveable { mutableStateOf(false) }
    var nameDraft by rememberSaveable(snapshot.petName) { mutableStateOf(snapshot.petName) }
    var previewStage by remember(snapshot.stage) { mutableStateOf(snapshot.stage) }
    val scope = rememberCoroutineScope()

    val speciesList = remember { PetCatalog.allSpecies }
    val initialPage = remember(snapshot.effectiveSpecies) {
        speciesList.indexOfFirst { it.id == snapshot.effectiveSpecies }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { speciesList.size })
    val displayedSpec = speciesList[pagerState.currentPage]
    val displayedStageSpec = remember(displayedSpec, previewStage) {
        displayedSpec.stages.firstOrNull { it.stage == previewStage } ?: displayedSpec.stages.first()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Rewards & Companion",
            onBack = onBack,
            actions = {
                if (snapshot.premiumEntitlement.isActive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFFD859).copy(alpha = if (colors.isDark) 0.18f else 0.24f))
                            .border(1.dp, Color(0xFFFFD859).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WorkspacePremium,
                                contentDescription = null,
                                tint = Color(0xFFFFCA28),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${snapshot.premiumEntitlement.daysRemaining}d Premium",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = LocalExecutingBottomClearance.current
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Existing user combined historical catchup banner
            if (snapshot.pendingExistingUserCatchup) {
                item(key = "existing_catchup") {
                    ExecutingCard(elevated = true, accentBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "History Synced · ${snapshot.bestStreak}-Day Best Streak",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${snapshot.unclaimedBadgeDays.size} milestone rewards earned from your past consistency.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    haptics.habitComplete()
                                    petController.triggerRewardClaim()
                                    onClaimCatchup()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                            ) {
                                Text("Claim All")
                            }
                        }
                    }
                }
            }

            if (snapshot.isClockRolledBack) {
                item(key = "clock_rollback_notice") {
                    ExecutingCard(accentBorder = true) {
                        Text(
                            text = "Device date moved backwards — new rewards and streak awards are paused until your clock catches up.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning
                        )
                    }
                }
            }

            // 1. PET STAGE CARD (Swipeable pet picker + live animated Cat + name, stage, mood)
            item(key = "pet_stage") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentSoft)
                                    .border(ExecutingBorders.hairline, colors.accentBorder, RoundedCornerShape(10.dp))
                                    .clickable(enabled = previewStage != snapshot.stage) {
                                        haptics.segmentSwitch()
                                        previewStage = snapshot.stage
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (previewStage != snapshot.stage) {
                                        "${previewStage.label.uppercase()} · PREVIEW"
                                    } else {
                                        "${previewStage.label.uppercase()} · STAGE ${previewStage.index + 1}/4"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
                                    color = colors.accent
                                )
                            }
                            if (petController.animState == PetAnimState.EVOLVE) {
                                TextButton(onClick = { petController.skipEvolution() }) {
                                    Text("Skip", color = colors.accent)
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    nameDraft = snapshot.petName
                                    showRenameDialog = true
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = snapshot.petName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Rename pet",
                                tint = colors.textTertiary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Swipeable Pet Picker with live animated preview & iconic scenic backdrop
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(265.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) { page ->
                        val spec = speciesList[page]
                        val isLockedPremium = !spec.isFree && !snapshot.premiumEntitlement.isActive
                        Box(modifier = Modifier.fillMaxSize()) {
                            PetCompanionCanvas(
                                species = spec.id,
                                stage = previewStage,
                                colors = colors,
                                auraLevel = snapshot.auraLevel,
                                activeAccessories = snapshot.activeAccessories,
                                premiumActive = snapshot.premiumEntitlement.isActive,
                                premiumUnlocks = snapshot.premiumEntitlement.activeUnlockIds,
                                controller = petController,
                                interactive = (page == pagerState.currentPage),
                                showPlatform = false,
                                showScenicBackdrop = false,
                                onTapPet = { haptics.buttonPress() },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (PetStageAssetRegistry.visualSpecFor(spec.id, previewStage) != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceElevated.copy(alpha = 0.86f))
                                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptics.buttonPress()
                                            show3DInspectDialog = true
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Autorenew,
                                            contentDescription = "Open 360 degree inspect view",
                                            tint = colors.accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "360° View",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                            if (isLockedPremium) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceElevated.copy(alpha = 0.88f))
                                        .border(1.dp, Color(0xFFFFD859).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFFFFCA28),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Locked · Premium",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pager dots & species label
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        speciesList.forEachIndexed { idx, _ ->
                            val selected = idx == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = if (selected) 16.dp else 6.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accent else colors.border)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${displayedSpec.displayName} · ${displayedStageSpec.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Mood: ${petController.moodLabel(displayedStageSpec.moodLabel)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        if (displayedSpec.isImplemented && snapshot.effectiveSpecies != displayedSpec.id &&
                            (displayedSpec.isFree || snapshot.premiumEntitlement.isActive)
                        ) {
                            Button(
                                onClick = {
                                    haptics.buttonPress()
                                    onSelectSpecies(displayedSpec.id)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                            ) {
                                Text("Select")
                            }
                        } else if (snapshot.effectiveSpecies == displayedSpec.id) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.successSoft)
                                    .border(1.dp, colors.success.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.success
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceRecessed)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Locked",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Locked",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Unlocked Accessories Chips
                    if (snapshot.unlockedAccessories.isNotEmpty() && displayedSpec.isImplemented) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(snapshot.unlockedAccessories.toList()) { acc ->
                                val equipped = acc in snapshot.activeAccessories
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (equipped) colors.accentSoft else colors.surfaceRecessed)
                                        .border(
                                            1.dp,
                                            if (equipped) colors.accentBorder else colors.borderSubtle,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            haptics.segmentSwitch()
                                            onToggleAccessory(acc)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (equipped) "${acc.title} ✓" else acc.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (equipped) colors.accent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1B. ALL PET SPECIES GALLERY (live animated previews for all 6 pets; locked badge preserves gating)
            item(key = "all_companions_gallery") {
                ExecutingCard {
                    Text(
                        text = "All Pets",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        speciesList.chunked(3).forEach { rowSpecs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowSpecs.forEach { spec ->
                                    val speciesIdx = speciesList.indexOf(spec)
                                    val isSelectedInPager = pagerState.currentPage == speciesIdx
                                    val isEquipped = snapshot.effectiveSpecies == spec.id
                                    val isLocked = !spec.isFree && !snapshot.premiumEntitlement.isActive
                                    val shortLabel = when (spec.id) {
                                        PetSpeciesId.CAT -> "Cat"
                                        else -> spec.displayName
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelectedInPager) colors.accentSoft else colors.surfaceRecessed)
                                            .border(
                                                width = if (isSelectedInPager) 1.3.dp else 1.dp,
                                                color = if (isSelectedInPager) colors.accentBorder else colors.borderSubtle,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                haptics.segmentSwitch()
                                                scope.launch {
                                                    pagerState.animateScrollToPage(speciesIdx)
                                                }
                                            }
                                            .padding(vertical = 8.dp, horizontal = 6.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(modifier = Modifier.size(66.dp)) {
                                                PetCompanionCanvas(
                                                    species = spec.id,
                                                    stage = previewStage,
                                                    colors = colors,
                                                    auraLevel = 0.42f,
                                                    activeAccessories = emptySet(),
                                                    premiumActive = false,
                                                    premiumUnlocks = emptySet(),
                                                    controller = previewController,
                                                    silhouetteMode = false,
                                                    showPlatform = false,
                                                    showScenicBackdrop = false,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = shortLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (isLocked) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .background(colors.surfaceElevated.copy(alpha = 0.92f))
                                                    .border(1.dp, colors.borderSubtle, CircleShape)
                                                    .padding(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Lock,
                                                    contentDescription = "Locked",
                                                    tint = colors.textTertiary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        } else if (isEquipped) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .background(colors.successSoft)
                                                    .border(1.dp, colors.success.copy(alpha = 0.55f), CircleShape)
                                                    .padding(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = "Active",
                                                    tint = colors.success,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(3 - rowSpecs.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 2. CURRENT STREAK, BEST STREAK, BAR TO NEXT REWARD
            item(key = "streak_progress") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StreakMetricTile(
                            label = "CURRENT STREAK",
                            value = "${snapshot.currentStreak}d",
                            highlight = snapshot.currentStreak > 0,
                            modifier = Modifier.weight(1f)
                        )
                        StreakMetricTile(
                            label = "BEST STREAK",
                            value = "${snapshot.bestStreak}d",
                            highlight = false,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val nextDay = snapshot.nextBadgeDay
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (nextDay != null) {
                                "Next milestone: $nextDay days"
                            } else {
                                "All milestones unlocked!"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (nextDay != null) {
                                "${snapshot.bestStreak} / $nextDay d"
                            } else {
                                "365+ d"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { snapshot.progressToNextReward },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colors.accent,
                        trackColor = colors.surfaceRecessed,
                        strokeCap = StrokeCap.Round
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your companion grows only from completed tasks — never fades or punishes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }

            // 3. EVOLUTION PATH (real coloured animated previews of all 4 stages; lock badge shows status only)
            item(key = "evolution_path") {
                ExecutingCard {
                    Text(
                        text = "Evolution Path",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PetStage.entries.forEach { st ->
                            val unlocked = snapshot.stage.index >= st.index
                            val isSelectedPreview = previewStage == st
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelectedPreview) colors.accentSoft else colors.surfaceRecessed)
                                    .border(
                                        width = if (isSelectedPreview) 1.2.dp else 1.dp,
                                        color = if (isSelectedPreview) colors.accentBorder else colors.borderSubtle,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        haptics.segmentSwitch()
                                        previewStage = st
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(modifier = Modifier.size(62.dp)) {
                                        PetCompanionCanvas(
                                            species = displayedSpec.id,
                                            stage = st,
                                            colors = colors,
                                            auraLevel = if (unlocked) 0.45f else 0.35f,
                                            activeAccessories = emptySet(),
                                            premiumActive = false,
                                            premiumUnlocks = emptySet(),
                                            controller = previewController,
                                            silhouetteMode = false,
                                            showPlatform = false,
                                            showScenicBackdrop = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Text(
                                        text = st.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (unlocked) colors.textPrimary else colors.textSecondary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${st.minBestStreak}d+",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (unlocked) colors.accent else colors.textTertiary
                                    )
                                }

                                if (!unlocked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(colors.surfaceElevated.copy(alpha = 0.92f))
                                            .border(1.dp, colors.borderSubtle, CircleShape)
                                            .padding(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Locked",
                                            tint = colors.textTertiary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. BADGES & MILESTONES (3, 7, 14, 30, 60, 90, 180, 365 days)
            item(key = "badges_and_rewards") {
                ExecutingCard {
                    Text(
                        text = "Milestones",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "30 days grants 7 days Premium · 90 days grants 14 days Premium",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        snapshot.badges.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { badge ->
                                    MilestoneBadgeTile(
                                        badge = badge,
                                        onClaim = {
                                            haptics.habitComplete()
                                            petController.triggerRewardClaim()
                                            onClaimBadge(badge.dayThreshold)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 5. PREMIUM v1 PERKS (animated preview per perk; unlocking stays gated) + HOME MINI PET OPT-IN
            item(key = "premium_and_home_pet") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Pets,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mini Pet on Home",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                            }
                            Text(
                                text = "Optional compact companion · tap or slide anywhere on Home",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = showHomeMiniPet,
                            onCheckedChange = { v ->
                                haptics.segmentSwitch()
                                onToggleHomeMiniPet(v)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Premium Perks",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumConfig.v1Unlocks.forEach { perk ->
                            val active = perk.id in snapshot.premiumEntitlement.activeUnlockIds
                            val previewAccessories = if (perk.id == PremiumConfig.V1_EXCLUSIVE_ACCESSORY_ID) {
                                setOf(PetAccessoryId.STARLIGHT_CROWN)
                            } else {
                                emptySet()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) colors.accentSoft else colors.surfaceRecessed)
                                    .border(
                                        1.dp,
                                        if (active) colors.accentBorder else colors.borderSubtle,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.size(54.dp)) {
                                    PetCompanionCanvas(
                                        species = displayedSpec.id,
                                        stage = previewStage,
                                        colors = colors,
                                        auraLevel = if (perk.id == PremiumConfig.V1_GOLDEN_AURA_ID) 0.9f else 0.35f,
                                        activeAccessories = previewAccessories,
                                        premiumActive = true,
                                        premiumUnlocks = setOf(perk.id),
                                        controller = previewController,
                                        silhouetteMode = false,
                                        showPlatform = false,
                                        showScenicBackdrop = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = perk.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = perk.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) colors.accentSoft else colors.surfaceElevated)
                                        .border(
                                            1.dp,
                                            if (active) Color(0xFFFFD859).copy(alpha = 0.65f) else colors.borderSubtle,
                                            CircleShape
                                        )
                                        .padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (active) Icons.Outlined.AutoAwesome else Icons.Outlined.Lock,
                                        contentDescription = if (active) "Unlocked" else "Locked",
                                        tint = if (active) Color(0xFFFFD859) else colors.textTertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Name Your Companion") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 24) nameDraft = it },
                    singleLine = true,
                    label = { Text("Companion Name") },
                    colors = executingTextFieldColors()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenamePet(nameDraft)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (show3DInspectDialog) {
        PetInteractive3DInspectDialog(
            speciesSpec = displayedSpec,
            initialStage = previewStage,
            auraLevel = snapshot.auraLevel,
            activeAccessories = snapshot.activeAccessories,
            onDismiss = { show3DInspectDialog = false }
        )
    }
}

@Composable
private fun StreakMetricTile(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlight) colors.accentSoft else colors.surfaceRecessed)
            .border(1.dp, if (highlight) colors.accentBorder else colors.borderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
            color = colors.textTertiary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (highlight) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun MilestoneBadgeTile(
    badge: MilestoneBadgeStatus,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val rewardText = buildString {
        badge.accessoryUnlock?.let { append(it.title) }
        badge.premiumGrantDays?.let {
            if (isNotEmpty()) append(" + ")
            append("${it}d Premium")
        }
        if (isEmpty()) append("Milestone Badge")
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    badge.canClaimNow -> colors.accentSoft
                    badge.isClaimed -> colors.successSoft
                    else -> colors.surfaceRecessed
                }
            )
            .border(
                width = if (badge.canClaimNow) 1.3.dp else 1.dp,
                color = when {
                    badge.canClaimNow -> colors.accent
                    badge.isClaimed -> colors.success.copy(alpha = 0.45f)
                    else -> colors.borderSubtle
                },
                shape = RoundedCornerShape(14.dp)
            )
            .let { m -> if (badge.canClaimNow) m.clickable { onClaim() } else m }
            .padding(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${badge.dayThreshold}d",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = when {
                    badge.canClaimNow -> colors.accent
                    badge.isClaimed -> colors.success
                    else -> colors.textPrimary
                }
            )
            when {
                badge.isClaimed -> Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Claimed",
                    tint = colors.success,
                    modifier = Modifier.size(16.dp)
                )
                badge.canClaimNow -> Text(
                    text = "CLAIM",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.accent
                )
                else -> Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Locked",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = badge.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = rewardText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = if (badge.premiumGrantDays != null) colors.accent else colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}


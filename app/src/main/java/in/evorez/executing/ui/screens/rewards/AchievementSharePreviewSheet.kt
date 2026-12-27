package `in`.evorez.executing.ui.screens.rewards

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.backup.AchievementShareCardData
import `in`.evorez.executing.data.backup.AchievementShareCardGenerator
import `in`.evorez.executing.data.backup.ShareCardFormat
import `in`.evorez.executing.domain.engine.AlternativeRewardCatalog
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EarnedProgramBadge
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.ResolvedRewardItem
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.BadgeDetailTier
import `in`.evorez.executing.ui.components.DisciplineBadgePalette
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun VaultRewardCard(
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
                                Text(stringResource(R.string.ui_cosmetic_alt), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Text(stringResource(R.string.ui_offline),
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
internal fun RewardHistoryRow(item: ResolvedRewardItem) {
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
internal fun FeaturedBadgeStatusStrip(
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
                    Text(stringResource(R.string.a11y_reset), color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun MaxAuraShowcaseCard(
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
                        Text(stringResource(R.string.ui_viii_the_executor),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = Color(0xFFFBBF24)
                        )
                    }
                    Text(stringResource(R.string.ui_365_day_celestial_max_aura),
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
                        Text(stringResource(R.string.ui_enable_max_aura),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFF8FAFC)
                        )
                        Text(stringResource(R.string.ui_respects_executing_motion_policy_lite_mode),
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
internal fun CollectibleBadgeTile(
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
                            contentDescription = stringResource(R.string.a11y_equipped_badge),
                            tint = badgeColors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        !isUnlocked -> Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.a11y_locked),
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
internal fun AchievementSharePreviewSheet(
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

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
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
            Text(stringResource(R.string.ui_share_achievement_card),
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
                Text(stringResource(R.string.ui_include_numeric_streak_summary),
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
internal fun ProgramBadgeTile(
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

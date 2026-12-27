package `in`.evorez.executing.ui.screens.onboarding

import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import `in`.evorez.executing.R
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.OnboardingEditionSpec
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.OnboardingPriorityArea
import `in`.evorez.executing.domain.engine.OnboardingStarterDraft
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.ExecutingBrandRed
import `in`.evorez.executing.ui.components.ExecutingSystemBarsEffect
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.components.premium.EditionCompactThumbnail
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.screens.settings.EncryptedBackupDecryptPasswordDialog
import `in`.evorez.executing.ui.screens.settings.readableBackupMessage
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

internal fun OnboardingPage1Beginning(
    isBackupBusy: Boolean,
    backupError: String?,
    onDismissError: () -> Unit,
    onGetStarted: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val heroReveal = remember { Animatable(if (policy.isOff) 1f else 0f) }
    LaunchedEffect(policy.isOff) {
        if (policy.isOff) {
            heroReveal.snapTo(1f)
        } else if (heroReveal.value < 1f) {
            heroReveal.animateTo(
                targetValue = 1f,
                animationSpec = ExecutingMotionTokens.contentSpec(policy)
            )
        }
    }

    // P3 Part 2: the welcome page is built strictly from semantic theme tokens, so Base Light
    // (WHITE + Sapphire) reads as the airy iOS look while Dark / AMOLED and the special editions
    // keep their own palette with zero white flashes or crimson leftovers.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    val v = heroReveal.value
                    alpha = v
                    val s = 0.96f + 0.04f * v
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Token-derived halo + logo tile (no hardcoded black disc, no crimson canvas art).
            Box(
                modifier = Modifier.size(112.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = colors.accent.copy(alpha = 0.07f))
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.18f),
                        radius = size.minDimension * 0.34f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.cardLarge))
                        .background(colors.surface)
                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.cardLarge)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.executing_logo),
                        contentDescription = stringResource(R.string.a11y_executing_logo_2),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.sm))
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(stringResource(R.string.ui_executing),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textTertiary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Less intention.\nMore execution.",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 40.sp,
                    letterSpacing = (-0.5).sp
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(stringResource(R.string.ui_build_better_habits_organize_your_day_and_turn_goals_into),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Honest value pillars only. No fabricated user counts, no fake star ratings.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OnboardingValuePillar(icon = Icons.Outlined.CenterFocusStrong, label = "Distraction-free focus")
                OnboardingValuePillar(icon = Icons.Outlined.Lock, label = "Encrypted, local-first")
                OnboardingValuePillar(icon = Icons.Outlined.CheckCircle, label = "Built for daily execution")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 24.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (backupError != null) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.card),
                    color = colors.dangerSoft,
                    border = BorderStroke(ExecutingBorders.hairline, colors.danger.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = backupError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.a11y_dismiss),
                                tint = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onGetStarted,
                enabled = !isBackupBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    disabledContainerColor = colors.accent.copy(alpha = 0.45f),
                    disabledContentColor = colors.onAccent.copy(alpha = 0.75f)
                )
            ) {
                Text(stringResource(R.string.ui_get_started),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = onRestoreBackup,
                enabled = !isBackupBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                border = BorderStroke(ExecutingBorders.hairline, colors.border),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = colors.textSecondary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBackupBusy) "Reading Backup…" else "Restore Backup",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

/** One honest, token-driven value pillar row (laurel badge + label). */
@Composable
internal fun OnboardingValuePillar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.card),
        color = colors.surface,
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
        shadowElevation = if (ExecutingTheme.resolved.shadowsEnabled) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
internal fun OnboardingEditionCard(
    spec: OnboardingEditionSpec,
    isSelected: Boolean,
    isDarkPreview: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ExecutingRadii.xl))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ExecutingRadii.xl),
        color = if (isSelected) colors.accentSoft.copy(alpha = 0.55f) else colors.surfaceElevated,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.accent else colors.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnboardingEditionMiniPreview(
                edition = spec.edition,
                isDark = isDarkPreview,
                accentColor = accentColor
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                if (!spec.isUnlocked) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary)
                            Text(stringResource(R.string.ui_pro_2), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                } else if (isSelected) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = colors.accent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.onAccent)
                            Text(stringResource(R.string.a11y_selected), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.onAccent)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightweight miniature component preview representing each of the 6 Editions without
 * mounting full Home screen graphs in the pager.
 */
internal data class OnboardingEditionSurfaceStyle(
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val cardAltBg: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val cardRadius: androidx.compose.ui.unit.Dp,
    val headerFont: FontFamily
)

internal fun onboardingEditionSurfaceStyle(
    edition: AppEdition,
    isDark: Boolean,
    accentColor: Color,
    fallback: `in`.evorez.executing.ui.theme.ExecutingColors
): OnboardingEditionSurfaceStyle {
    return when (edition) {
        AppEdition.CLASSIC -> OnboardingEditionSurfaceStyle(
            bgTop = fallback.background,
            bgBottom = fallback.surfaceRecessed,
            cardBg = fallback.surfaceElevated,
            cardAltBg = fallback.surface,
            border = fallback.border,
            accent = accentColor,
            onAccent = Color.White,
            accentSoft = accentColor.copy(alpha = 0.14f),
            inkPrimary = fallback.textPrimary,
            inkSecondary = fallback.textSecondary,
            cardRadius = 16.dp,
            headerFont = FontFamily.Default
        )
        AppEdition.VERTEX -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF090B0E) else Color(0xFFF2F4F8),
            bgBottom = if (isDark) Color(0xFF0E1218) else Color(0xFFE9EDF4),
            cardBg = if (isDark) Color(0xFF141820) else Color.White,
            cardAltBg = if (isDark) Color(0xFF1A202B) else Color(0xFFF7F9FC),
            border = if (isDark) Color(0xFF283142) else Color(0xFFD5DCE8),
            accent = accentColor,
            onAccent = Color.White,
            accentSoft = accentColor.copy(alpha = 0.15f),
            inkPrimary = if (isDark) Color(0xFFF4F6FA) else Color(0xFF11151E),
            inkSecondary = if (isDark) Color(0xFF98A3B8) else Color(0xFF535E73),
            cardRadius = 8.dp,
            headerFont = FontFamily.Monospace
        )
        AppEdition.NEON -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF060612) else Color(0xFF0E1124),
            bgBottom = if (isDark) Color(0xFF0B0E24) else Color(0xFF141834),
            cardBg = Color(0xFF121735),
            cardAltBg = Color(0xFF181E42),
            border = Color(0xFF00E5FF).copy(alpha = 0.36f),
            accent = Color(0xFF00E5FF),
            onAccent = Color(0xFF050814),
            accentSoft = Color(0xFF00E5FF).copy(alpha = 0.16f),
            inkPrimary = Color(0xFFF4F8FF),
            inkSecondary = Color(0xFF9CA8D2),
            cardRadius = 10.dp,
            headerFont = FontFamily.Monospace
        )
        AppEdition.LUMINA -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF0F1224) else Color(0xFFF5F1FC),
            bgBottom = if (isDark) Color(0xFF161A33) else Color(0xFFEDE7FA),
            cardBg = if (isDark) Color(0xFF1C213D) else Color(0xFFFFFFFF),
            cardAltBg = if (isDark) Color(0xFF242B4D) else Color(0xFFF7F4FD),
            border = if (isDark) Color(0xFF394170) else Color(0xFFE0D6F6),
            accent = Color(0xFF8B5CF6),
            onAccent = Color.White,
            accentSoft = Color(0xFF8B5CF6).copy(alpha = 0.16f),
            inkPrimary = if (isDark) Color(0xFFF4F2FF) else Color(0xFF1C1732),
            inkSecondary = if (isDark) Color(0xFFB3AFD6) else Color(0xFF5F5880),
            cardRadius = 20.dp,
            headerFont = FontFamily.Default
        )
        AppEdition.MOCHI -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF181523) else Color(0xFFFFF7F1),
            bgBottom = if (isDark) Color(0xFF201C2F) else Color(0xFFFDF0E8),
            cardBg = if (isDark) Color(0xFF262138) else Color.White,
            cardAltBg = if (isDark) Color(0xFF2E2944) else Color(0xFFFFF2EA),
            border = if (isDark) Color(0xFF3F3859) else Color(0xFFF1DDD0),
            accent = Color(0xFFFF7A59),
            onAccent = Color.White,
            accentSoft = Color(0xFFFF7A59).copy(alpha = 0.17f),
            inkPrimary = if (isDark) Color(0xFFFDF8F5) else Color(0xFF281D2B),
            inkSecondary = if (isDark) Color(0xFFC2B7CC) else Color(0xFF6B5C70),
            cardRadius = 22.dp,
            headerFont = FontFamily.Default
        )
        AppEdition.AURA -> OnboardingEditionSurfaceStyle(
            bgTop = if (isDark) Color(0xFF12110F) else Color(0xFFFAF6EE),
            bgBottom = if (isDark) Color(0xFF181613) else Color(0xFFF3EDE1),
            cardBg = if (isDark) Color(0xFF1E1C18) else Color(0xFFFFFDF9),
            cardAltBg = if (isDark) Color(0xFF26231E) else Color(0xFFF5EFE4),
            border = if (isDark) Color(0xFF35312A) else Color(0xFFE4DACB),
            accent = accentColor,
            onAccent = Color.White,
            accentSoft = accentColor.copy(alpha = 0.14f),
            inkPrimary = if (isDark) Color(0xFFF7F3EA) else Color(0xFF1E1B16),
            inkSecondary = if (isDark) Color(0xFFB7AF9F) else Color(0xFF6B6256),
            cardRadius = 14.dp,
            headerFont = FontFamily.Serif
        )
    }
}

/**
 * Lightweight miniature component preview representing each of the 6 Editions without
 * mounting full Home screen graphs in the pager.
 */
@Composable
internal fun OnboardingEditionMiniPreview(
    edition: AppEdition,
    isDark: Boolean,
    @Suppress("UNUSED_PARAMETER") accentColor: Color
) {
    EditionCompactThumbnail(
        edition = edition,
        isDark = isDark,
        height = 186.dp
    )
}

@Composable

package com.evorez.executing.ui.screens.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingProgressRing
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingSpacing
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@Composable
fun AppearanceStudioScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetAppearance: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    // Transient UI slider state: live preview inside the Studio without triggering DataStore writes
    // or full root theme invalidation on every drag frame; persisted cleanly on release.
    var vibrancyDraft by remember(settings.accentIntensity) { mutableFloatStateOf(settings.accentIntensity) }
    var lastDetentBucket by remember(settings.accentIntensity) {
        mutableIntStateOf((settings.accentIntensity * 20f).roundToInt())
    }
    val previewAccent = remember(colors.accent, colors.surfaceMuted, settings.accentIntensity, vibrancyDraft) {
        val ratio = (vibrancyDraft - 0.65f) / (1.1f - 0.65f)
        val baseRatio = (settings.accentIntensity - 0.65f) / (1.1f - 0.65f)
        if (vibrancyDraft == settings.accentIntensity) colors.accent
        else lerp(colors.surfaceMuted, colors.accent, (0.65f + ratio * 0.45f).coerceIn(0.55f, 1f) / (0.65f + baseRatio * 0.45f).coerceAtLeast(0.55f))
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Appearance Studio",
            subtitle = "Surface & accent palette",
            onBack = onBack,
            actions = {
                TextButton(onClick = {
                    haptics.buttonPress()
                    onResetAppearance()
                }) {
                    Text("Reset", color = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "special_editions") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SPECIAL EDITIONS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = Color(0xFF6B3DF5).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "NEW UI + FUNCTIONS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF9B6BFF),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val isAuroraActive = settings.appEdition == AppEdition.AURORA
                    val isVertexActive = settings.appEdition == AppEdition.VERTEX
                    val isObsidianActive = settings.appEdition == AppEdition.OBSIDIAN
                    val isNeonActive = settings.appEdition == AppEdition.NEON
                    val isLuminaActive = settings.appEdition == AppEdition.LUMINA
                    val isHaloActive = settings.appEdition == AppEdition.HALO
                    val isNovaActive = settings.appEdition == AppEdition.NOVA
                    val isGlacierActive = settings.appEdition == AppEdition.GLACIER
                    // Special Editions only (basic appearances stay strictly in Base Appearance)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF5D42A6), Color(0xFF3E2975))
                                    )
                                )
                                .border(
                                    width = if (isAuroraActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isAuroraActive) Color(0xFFD5B7FF) else Color(0xFF7B5AC8),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isAuroraActive) AppEdition.CLASSIC else AppEdition.AURORA
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Aurora",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Sunrise horizon UI, streak crests, trend curve & dedicated creator",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isAuroraActive) Color(0xFFD5B7FF) else Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = if (isAuroraActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isAuroraActive) Color(0xFF2B1A59) else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF0A1408), Color(0xFF1A3311))
                                    )
                                )
                                .border(
                                    width = if (isVertexActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isVertexActive) Color(0xFF7CFF1B) else Color(0xFF2F5E1E),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isVertexActive) AppEdition.CLASSIC else AppEdition.VERTEX
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Vertex",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Performance & discipline · Obsidian-lime glass, score suite & settings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFC5DEC0)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isVertexActive) Color(0xFF7CFF1B) else Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isVertexActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isVertexActive) Color(0xFF071204) else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF090612), Color(0xFF28104B))
                                    )
                                )
                                .border(
                                    width = if (isObsidianActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isObsidianActive) Color(0xFFA855F7) else Color(0xFF5B21B6),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isObsidianActive) AppEdition.CLASSIC else AppEdition.OBSIDIAN
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Obsidian",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Dark, cinematic & focused · Royal purple AMOLED, insights & focus suite",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFDCD0F8)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isObsidianActive) Color(0xFFA855F7) else Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isObsidianActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF0A1228), Color(0xFF2D1658))
                                    )
                                )
                                .border(
                                    width = if (isNeonActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isNeonActive) Color(0xFF00F0FF) else Color(0xFF38BDF8),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isNeonActive) AppEdition.CLASSIC else AppEdition.NEON
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Neon",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Futuristic & electric · Cyan-violet glass, summit art & streak calendar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFCDE9FF)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isNeonActive) Color(0xFF00F0FF) else Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isNeonActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isNeonActive) Color(0xFF061020) else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFEEE8FF), Color(0xFFFFEDE4))
                                    )
                                )
                                .border(
                                    width = if (isLuminaActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isLuminaActive) Color(0xFF7C3AED) else Color(0xFFD6C7FA),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isLuminaActive) AppEdition.CLASSIC else AppEdition.LUMINA
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Lumina",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF1F1638)
                                    )
                                    Text(
                                        text = "Pastel sunrise horizon · Streak calendar, smart insights & focus timer",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF564B7A)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isLuminaActive) Color(0xFF7C3AED) else Color(0xFF7C3AED).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isLuminaActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isLuminaActive) Color.White else Color(0xFF5B21B6),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFEEEAFF), Color(0xFFE7EEFF))
                                    )
                                )
                                .border(
                                    width = if (isHaloActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isHaloActive) Color(0xFF704BF2) else Color(0xFFD5C8FF),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isHaloActive) AppEdition.CLASSIC else AppEdition.HALO
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Halo",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF1A1532)
                                    )
                                    Text(
                                        text = "Pearl-lavender skyline · Completion ring, streak crest & weekly bars",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF5E5485)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isHaloActive) Color(0xFF704BF2) else Color(0xFF704BF2).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isHaloActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isHaloActive) Color.White else Color(0xFF5634D1),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFECE2FF), Color(0xFFFFE4D6))
                                    )
                                )
                                .border(
                                    width = if (isNovaActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isNovaActive) Color(0xFFFF773D) else Color(0xFFE3C8F8),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isNovaActive) AppEdition.CLASSIC else AppEdition.NOVA
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Nova",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF171329)
                                    )
                                    Text(
                                        text = "Violet-coral glass bento · Flame streak card, emerald bars & floating CTA",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF61547A)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isNovaActive) Color(0xFFFF773D) else Color(0xFF805AF2).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isNovaActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isNovaActive) Color.White else Color(0xFF643FE0),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFDAE7FF), Color(0xFFF3F7FF))
                                    )
                                )
                                .border(
                                    width = if (isGlacierActive) ExecutingBorders.focused else ExecutingBorders.hairline,
                                    color = if (isGlacierActive) Color(0xFF1B5CFF) else Color(0xFFC8DBFF),
                                    shape = RoundedCornerShape(ExecutingRadii.md)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings {
                                        it.copy(
                                            appEdition = if (isGlacierActive) AppEdition.CLASSIC else AppEdition.GLACIER
                                        )
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Glacier",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF0E172E)
                                    )
                                    Text(
                                        text = "Ice-blue & periwinkle · Weekly progress bar, area curve & pastel categories",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF51607D)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (isGlacierActive) Color(0xFF1B5CFF) else Color(0xFF1B5CFF).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isGlacierActive) "Active · Tap to Exit" else "Activate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isGlacierActive) Color.White else Color(0xFF1B5CFF),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "live_preview") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = 0.78f,
                            centerLabel = "78%",
                            centerSubLabel = "Live",
                            size = 86.dp,
                            progressColor = previewAccent
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Text("Execute the day.", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            LinearProgressIndicator(
                                progress = { 0.72f },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                                color = previewAccent,
                                trackColor = colors.surfaceMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UnifiedPreviewPill("Action", previewAccent, colors.onAccent)
                                UnifiedPreviewPill("Selected", previewAccent, colors.onAccent)
                            }
                        }
                    }
                }
            }

            // Simplified Base Appearances: AMOLED (Dark), White (Light), System
            item(key = "base_appearances") {
                ExecutingCard {
                    Text("BASE APPEARANCE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BaseAppearance.entries.forEach { base ->
                            val selected = settings.baseAppearance == base && settings.appEdition == AppEdition.CLASSIC
                            val (previewBg, previewSurface, previewDot) = when (base) {
                                BaseAppearance.AMOLED -> Triple(Color(0xFF000000), Color(0xFF13161C), previewAccent)
                                BaseAppearance.WHITE -> Triple(Color(0xFFF6F7FA), Color(0xFFFFFFFF), previewAccent)
                                BaseAppearance.SYSTEM -> Triple(colors.background, colors.surfaceElevated, previewAccent)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ExecutingRadii.sm))
                                    .background(if (selected) colors.surfaceMuted else colors.surfaceRecessed)
                                    .border(
                                        width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                        color = if (selected) colors.accent else colors.borderSubtle,
                                        shape = RoundedCornerShape(ExecutingRadii.sm)
                                    )
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings {
                                            it.copy(
                                                appEdition = AppEdition.CLASSIC,
                                                baseAppearance = base
                                            )
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(previewBg)
                                        .border(ExecutingBorders.hairline, colors.border, RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(previewSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(previewDot)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(base.label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(base.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Active", tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Five Signature Vivid Accents + lag-free Vibrancy Slider
            item(key = "signature_accents") {
                ExecutingCard {
                    Text("SIGNATURE ACCENT", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = settings.accentPalette == palette
                            val swatch = Color(android.graphics.Color.parseColor(palette.hexPreview))
                            val checkTint = if (palette == AccentPalette.GOLDEN) Color(0xFF1F1600) else Color.White
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.copy(accentPalette = palette) }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(swatch.copy(alpha = if (selected) 0.22f else 0f))
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.dp else 0.75.dp,
                                                color = if (selected) colors.textPrimary else swatch.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = palette.label, tint = checkTint, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = palette.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.textPrimary else colors.textTertiary
                                )
                            }
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Accent Vibrancy", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text(
                            text = "${(vibrancyDraft * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textPrimary
                        )
                    }
                    Slider(
                        value = vibrancyDraft,
                        onValueChange = { v ->
                            vibrancyDraft = v
                            val bucket = (v * 20f).roundToInt()
                            if (bucket != lastDetentBucket) {
                                lastDetentBucket = bucket
                                haptics.sliderDetent()
                            }
                        },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(accentIntensity = vibrancyDraft) }
                        },
                        valueRange = 0.65f..1.1f
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedPreviewPill(label: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

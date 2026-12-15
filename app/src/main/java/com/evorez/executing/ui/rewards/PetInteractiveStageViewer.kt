package com.evorez.executing.ui.rewards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetSpeciesSpec
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen interactive 360-degree & pinch-to-zoom companion studio.
 * Reusable across any species registered in [PetStageAssetRegistry].
 */
@Composable
fun PetInteractive3DInspectDialog(
    speciesSpec: PetSpeciesSpec,
    initialStage: PetStage,
    auraLevel: Float,
    activeAccessories: Set<PetAccessoryId>,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()

    var selectedStage by remember(initialStage) { mutableStateOf(initialStage) }
    var goldenLighting by remember { mutableStateOf(selectedStage == PetStage.LEGENDARY) }
    var yawDeg by remember { mutableFloatStateOf(0f) }
    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    val yawAnim = remember { Animatable(0f) }
    val zoomAnim = remember { Animatable(1f) }

    val controller = rememberPetAnimationController(
        isVisibleOnScreen = true,
        reducedMotion = reducedMotion,
        isNight = false,
        isBrokenStreak = false
    )

    val visualSpec = PetStageAssetRegistry.visualSpecFor(speciesSpec.id, selectedStage)
    val backendStatus = PetStageAssetRegistry.backendStatusFor(speciesSpec.id, selectedStage)

    fun resetCamera() {
        scope.launch {
            yawAnim.snapTo(yawDeg)
            zoomAnim.snapTo(zoomScale)
            launch {
                yawAnim.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) {
                    yawDeg = value
                }
            }
            launch {
                zoomAnim.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow)) {
                    zoomScale = value
                }
            }
            pitchDeg = 0f
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val bgGradient = if (colors.isDark) {
            listOf(Color(0xFF0A0B12), Color(0xFF151226), Color(0xFF090A0F))
        } else {
            listOf(Color(0xFFFDF8F2), Color(0xFFF4EAE0), Color(0xFFF9F5F0))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(bgGradient))
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${speciesSpec.displayName} · ${selectedStage.label}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.accentSoft
                        ) {
                            Text(
                                text = if (backendStatus.backend == PetRenderBackend.REAL_3D_GLTF) "3D" else "2.5D · 360°",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Drag to rotate 360° · Pinch to zoom · Double-tap to reset",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = {
                        haptics.buttonPress()
                        goldenLighting = !goldenLighting
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.WbSunny,
                            contentDescription = "Toggle golden lighting",
                            tint = if (goldenLighting) Color(0xFFF59E0B) else colors.textSecondary
                        )
                    }
                    IconButton(onClick = {
                        haptics.buttonPress()
                        resetCamera()
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reset view",
                            tint = colors.textSecondary
                        )
                    }
                    IconButton(onClick = {
                        haptics.buttonPress()
                        onDismiss()
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            // Interactive 360° + pinch-to-zoom viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.radialGradient(
                            colors = if (goldenLighting) {
                                listOf(
                                    Color(0xFFFFD670).copy(alpha = if (colors.isDark) 0.16f else 0.24f),
                                    Color.Transparent
                                )
                            } else {
                                listOf(
                                    colors.accent.copy(alpha = if (colors.isDark) 0.10f else 0.08f),
                                    Color.Transparent
                                )
                            }
                        )
                    )
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            zoomScale = (zoomScale * zoom).coerceIn(0.80f, 2.60f)
                            yawDeg = (yawDeg + pan.x * 0.45f) % 360f
                            pitchDeg = (pitchDeg - pan.y * 0.22f).coerceIn(-22f, 22f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                haptics.segmentSwitch()
                                resetCamera()
                            },
                            onTap = {
                                haptics.buttonPress()
                                controller.triggerTap()
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (visualSpec != null) {
                    PetPhotorealisticRenderer(
                        spec = visualSpec,
                        colors = colors,
                        auraLevel = auraLevel,
                        activeAccessories = activeAccessories,
                        controller = controller,
                        interactive = false,
                        orbitYawDeg = yawDeg,
                        orbitPitchDeg = pitchDeg,
                        zoomScale = zoomScale,
                        lightingBoost = if (goldenLighting) 1.35f else 0.95f,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PetCompanionCanvas(
                        species = speciesSpec.id,
                        stage = selectedStage,
                        colors = colors,
                        auraLevel = auraLevel,
                        activeAccessories = activeAccessories,
                        premiumActive = false,
                        premiumUnlocks = emptySet(),
                        controller = controller,
                        interactive = false,
                        showPlatform = false,
                        showScenicBackdrop = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Live angle & zoom telemetry pill
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated.copy(alpha = 0.82f))
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Autorenew,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    val normAngle = (((yawDeg % 360f) + 360f) % 360f).roundToInt()
                    Text(
                        text = "${normAngle}° · ${(zoomScale * 100).roundToInt()}% · ${controller.moodLabel(selectedStage.label)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary
                    )
                }
            }

            // Stage Selector Pills (all 4 stages)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PetStage.entries.forEach { st ->
                    val active = st == selectedStage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) colors.accentSoft else colors.surfaceElevated)
                            .border(
                                width = if (active) 1.3.dp else 1.dp,
                                color = if (active) colors.accentBorder else colors.borderSubtle,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                haptics.segmentSwitch()
                                selectedStage = st
                                goldenLighting = (st == PetStage.LEGENDARY)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = st.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) colors.accent else colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive animation trigger bar (verifies breathing, blinking, ear/tail, look, stretch, sleep, happy, evolve)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InspectAnimChip("Awake / Idle", !controller.isManualSleep && controller.animState == PetAnimState.IDLE, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                    haptics.buttonPress()
                    controller.setManualSleep(false)
                }
                InspectAnimChip("Slow Blink", controller.animState == PetAnimState.SLOW_BLINK, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                    haptics.buttonPress()
                    controller.triggerSlowBlink()
                }
                if (speciesSpec.id == PetSpeciesId.PHOENIX) {
                    InspectAnimChip("Ruffle", controller.animState == PetAnimState.PAW_LICK, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                        haptics.buttonPress()
                        controller.triggerFeatherRuffle()
                    }
                    InspectAnimChip("Take-Off", controller.animState == PetAnimState.TASK_DONE, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                        haptics.buttonPress()
                        controller.triggerWingTakeOff()
                    }
                }
                if (speciesSpec.id == PetSpeciesId.WOLF) {
                    InspectAnimChip("Walk", controller.animState == PetAnimState.WALK, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                        haptics.buttonPress()
                        controller.triggerWalk()
                    }
                    InspectAnimChip("Howl", controller.animState == PetAnimState.HOWL, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                        haptics.buttonPress()
                        controller.triggerHowl()
                    }
                }
                InspectAnimChip("Look Around", controller.animState == PetAnimState.LOOK_AROUND, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                    haptics.buttonPress()
                    controller.triggerLookAround()
                }
                InspectAnimChip("Stretch", controller.animState == PetAnimState.STRETCH, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                    haptics.buttonPress()
                    controller.triggerStretch()
                }
                InspectAnimChip("Sleep", controller.isManualSleep, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                    haptics.buttonPress()
                    controller.setManualSleep(!controller.isManualSleep)
                }
                InspectAnimChip("Task Happy", controller.animState == PetAnimState.ALL_TASKS_DONE, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                    haptics.habitComplete()
                    controller.triggerAllTasksDone()
                }
                InspectAnimChip("Evolve FX", controller.animState == PetAnimState.EVOLVE, colors.accent, colors.surfaceElevated, colors.textPrimary) {
                    haptics.celebration()
                    val next = PetStage.entries[(selectedStage.index + 1) % PetStage.entries.size]
                    selectedStage = next
                    goldenLighting = (next == PetStage.LEGENDARY)
                    controller.triggerEvolution(next)
                }
            }
        }
    }
}

@Composable
private fun InspectAnimChip(
    label: String,
    active: Boolean,
    accent: Color,
    surface: Color,
    ink: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) accent.copy(alpha = 0.16f) else surface)
            .border(1.dp, if (active) accent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (label == "Evolve FX") {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = if (active) accent else ink,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
            color = if (active) accent else ink
        )
    }
}

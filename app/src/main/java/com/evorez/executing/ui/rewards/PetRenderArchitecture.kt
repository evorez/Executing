package com.evorez.executing.ui.rewards

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import com.evorez.executing.R
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage

/**
 * Reusable rendering backend descriptor shared across all companion species & evolution stages.
 * When genuine rigged/textured `.glb`/`.gltf` 3D character models become available for a species,
 * populate `modelAssetPath` on [PetStageVisualSpec] and switch backend to [REAL_3D_GLTF] without
 * altering progression, rewards, UI, or controller APIs.
 */
enum class PetRenderBackend {
    REAL_3D_GLTF,
    PHOTOREALISTIC_2D_FALLBACK,
    PROCEDURAL_LEGACY
}

@Immutable
data class Pet3DBlockerStatus(
    val backend: PetRenderBackend,
    val blockerReason: String?
)

@Immutable
data class PetTailRigSpec(
    val region: Rect,
    val pivot: Offset,
    val tipOnRight: Boolean
)

@Immutable
data class PetStageVisualSpec(
    val species: PetSpeciesId,
    val stage: PetStage,
    @DrawableRes val spriteRes: Int,
    val modelAssetPath: String? = null,
    val headCenter: Offset,
    val neckY: Float,
    val chestCenter: Offset,
    val pawBaselineY: Float,
    val leftEye: Offset,
    val rightEye: Offset,
    val eyeRadiusX: Float,
    val eyeRadiusY: Float,
    val eyelidFurColor: Color,
    val leftEarTip: Offset,
    val rightEarTip: Offset,
    val tailRig: PetTailRigSpec,
    val rearCoatColor: Color,
    val capeTrimColor: Color? = null,
    val goldenLightingBoost: Float = 1f
)

/**
 * Central asset & anatomical rig registry for photorealistic character companions.
 * Phase 01 registers the free Ginger Tabby Cat across all 4 evolution stages.
 * Phases 02+ simply register their 4 stage assets here to inherit full mesh animation,
 * 360-degree turntable orbit, pinch-to-zoom, natural lighting, and evolution transitions.
 */
object PetStageAssetRegistry {
    const val THREE_D_BLOCKER_REPORT: String =
        "No rigged/textured .glb/.gltf character assets or offline 3D engine (Filament/Sceneview) " +
            "dependencies are present in this sandbox; using realistic 2D skeletal-mesh fallback " +
            "with interactive 360-degree turntable rotation, pinch-to-zoom, and directional lighting."

    private val catSpecs: Map<PetStage, PetStageVisualSpec> = mapOf(
        PetStage.BABY to PetStageVisualSpec(
            species = PetSpeciesId.CAT,
            stage = PetStage.BABY,
            spriteRes = R.drawable.pet_cat_baby,
            headCenter = Offset(0.548f, 0.478f),
            neckY = 0.625f,
            chestCenter = Offset(0.530f, 0.725f),
            pawBaselineY = 0.945f,
            leftEye = Offset(0.499f, 0.499f),
            rightEye = Offset(0.618f, 0.486f),
            eyeRadiusX = 0.032f,
            eyeRadiusY = 0.025f,
            eyelidFurColor = Color(0xFFDCAD86),
            leftEarTip = Offset(0.356f, 0.349f),
            rightEarTip = Offset(0.685f, 0.298f),
            tailRig = PetTailRigSpec(
                region = Rect(0.18f, 0.70f, 0.39f, 0.89f),
                pivot = Offset(0.38f, 0.83f),
                tipOnRight = false
            ),
            rearCoatColor = Color(0xFFCB7129),
            goldenLightingBoost = 1.0f
        ),
        PetStage.YOUNG to PetStageVisualSpec(
            species = PetSpeciesId.CAT,
            stage = PetStage.YOUNG,
            spriteRes = R.drawable.pet_cat_young,
            headCenter = Offset(0.427f, 0.340f),
            neckY = 0.470f,
            chestCenter = Offset(0.450f, 0.620f),
            pawBaselineY = 0.940f,
            leftEye = Offset(0.388f, 0.360f),
            rightEye = Offset(0.483f, 0.345f),
            eyeRadiusX = 0.025f,
            eyeRadiusY = 0.020f,
            eyelidFurColor = Color(0xFFE4BE9B),
            leftEarTip = Offset(0.275f, 0.226f),
            rightEarTip = Offset(0.536f, 0.184f),
            tailRig = PetTailRigSpec(
                region = Rect(0.61f, 0.43f, 0.89f, 0.86f),
                pivot = Offset(0.62f, 0.82f),
                tipOnRight = true
            ),
            rearCoatColor = Color(0xFFD2772D),
            goldenLightingBoost = 1.05f
        ),
        PetStage.ELITE to PetStageVisualSpec(
            species = PetSpeciesId.CAT,
            stage = PetStage.ELITE,
            spriteRes = R.drawable.pet_cat_elite,
            headCenter = Offset(0.438f, 0.250f),
            neckY = 0.385f,
            chestCenter = Offset(0.440f, 0.560f),
            pawBaselineY = 0.938f,
            leftEye = Offset(0.402f, 0.261f),
            rightEye = Offset(0.490f, 0.255f),
            eyeRadiusX = 0.024f,
            eyeRadiusY = 0.018f,
            eyelidFurColor = Color(0xFFDFAC7E),
            leftEarTip = Offset(0.313f, 0.125f),
            rightEarTip = Offset(0.554f, 0.116f),
            tailRig = PetTailRigSpec(
                region = Rect(0.61f, 0.29f, 0.90f, 0.85f),
                pivot = Offset(0.62f, 0.79f),
                tipOnRight = true
            ),
            rearCoatColor = Color(0xFFC86E26),
            goldenLightingBoost = 1.12f
        ),
        PetStage.LEGENDARY to PetStageVisualSpec(
            species = PetSpeciesId.CAT,
            stage = PetStage.LEGENDARY,
            spriteRes = R.drawable.pet_cat_legendary,
            headCenter = Offset(0.486f, 0.298f),
            neckY = 0.435f,
            chestCenter = Offset(0.480f, 0.605f),
            pawBaselineY = 0.939f,
            leftEye = Offset(0.444f, 0.311f),
            rightEye = Offset(0.532f, 0.308f),
            eyeRadiusX = 0.024f,
            eyeRadiusY = 0.017f,
            eyelidFurColor = Color(0xFFE7B174),
            leftEarTip = Offset(0.361f, 0.174f),
            rightEarTip = Offset(0.611f, 0.175f),
            tailRig = PetTailRigSpec(
                region = Rect(0.66f, 0.30f, 0.96f, 0.82f),
                pivot = Offset(0.67f, 0.77f),
                tipOnRight = true
            ),
            rearCoatColor = Color(0xFF5D2A8A),
            capeTrimColor = Color(0xFFF3C65F),
            goldenLightingBoost = 1.32f
        )
    )

    fun visualSpecFor(species: PetSpeciesId, stage: PetStage): PetStageVisualSpec? = when (species) {
        PetSpeciesId.CAT -> catSpecs[stage]
        else -> null
    }

    fun backendStatusFor(species: PetSpeciesId, stage: PetStage): Pet3DBlockerStatus {
        val spec = visualSpecFor(species, stage)
        return when {
            spec?.modelAssetPath != null -> Pet3DBlockerStatus(
                backend = PetRenderBackend.REAL_3D_GLTF,
                blockerReason = null
            )
            spec != null -> Pet3DBlockerStatus(
                backend = PetRenderBackend.PHOTOREALISTIC_2D_FALLBACK,
                blockerReason = THREE_D_BLOCKER_REPORT
            )
            else -> Pet3DBlockerStatus(
                backend = PetRenderBackend.PROCEDURAL_LEGACY,
                blockerReason = THREE_D_BLOCKER_REPORT
            )
        }
    }
}

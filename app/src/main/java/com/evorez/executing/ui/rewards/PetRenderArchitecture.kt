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
data class PetWingRigSpec(
    val leftRegion: Rect,
    val leftPivot: Offset,
    val rightRegion: Rect? = null,
    val rightPivot: Offset? = null,
    val flapAmplitudeDeg: Float = 8f,
    val flapFrequencyHz: Float = 1.25f,
    val isAirborneHover: Boolean = false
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
    val rightEye: Offset?,
    val eyeRadiusX: Float,
    val eyeRadiusY: Float,
    val eyelidFurColor: Color,
    val leftEarTip: Offset,
    val rightEarTip: Offset,
    val tailRig: PetTailRigSpec,
    val wingRig: PetWingRigSpec? = null,
    val rearCoatColor: Color,
    val capeTrimColor: Color? = null,
    val goldenLightingBoost: Float = 1f,
    val fireEmbersIntensity: Float = 0f,
    val lavenderEnergyIntensity: Float = 0f,
    val supportsQuadrupedWalk: Boolean = false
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

    private val phoenixSpecs: Map<PetStage, PetStageVisualSpec> = mapOf(
        PetStage.BABY to PetStageVisualSpec(
            species = PetSpeciesId.PHOENIX,
            stage = PetStage.BABY,
            spriteRes = R.drawable.pet_phoenix_baby,
            headCenter = Offset(0.635f, 0.495f),
            neckY = 0.605f,
            chestCenter = Offset(0.655f, 0.750f),
            pawBaselineY = 0.945f,
            leftEye = Offset(0.585f, 0.515f),
            rightEye = Offset(0.708f, 0.486f),
            eyeRadiusX = 0.042f,
            eyeRadiusY = 0.036f,
            eyelidFurColor = Color(0xFFE7823B),
            leftEarTip = Offset(0.530f, 0.340f),
            rightEarTip = Offset(0.740f, 0.390f),
            tailRig = PetTailRigSpec(
                region = Rect(0.16f, 0.69f, 0.40f, 0.90f),
                pivot = Offset(0.39f, 0.84f),
                tipOnRight = false
            ),
            wingRig = PetWingRigSpec(
                leftRegion = Rect(0.37f, 0.64f, 0.56f, 0.87f),
                leftPivot = Offset(0.52f, 0.68f),
                rightRegion = null,
                rightPivot = null,
                flapAmplitudeDeg = 5.5f,
                flapFrequencyHz = 1.35f,
                isAirborneHover = false
            ),
            rearCoatColor = Color(0xFFD95B1C),
            goldenLightingBoost = 1.05f,
            fireEmbersIntensity = 0.35f
        ),
        PetStage.YOUNG to PetStageVisualSpec(
            species = PetSpeciesId.PHOENIX,
            stage = PetStage.YOUNG,
            spriteRes = R.drawable.pet_phoenix_young,
            headCenter = Offset(0.495f, 0.370f),
            neckY = 0.485f,
            chestCenter = Offset(0.460f, 0.610f),
            pawBaselineY = 0.942f,
            leftEye = Offset(0.482f, 0.382f),
            rightEye = null,
            eyeRadiusX = 0.025f,
            eyeRadiusY = 0.020f,
            eyelidFurColor = Color(0xFFD95624),
            leftEarTip = Offset(0.345f, 0.275f),
            rightEarTip = Offset(0.470f, 0.255f),
            tailRig = PetTailRigSpec(
                region = Rect(0.58f, 0.70f, 0.90f, 0.92f),
                pivot = Offset(0.59f, 0.74f),
                tipOnRight = true
            ),
            wingRig = PetWingRigSpec(
                leftRegion = Rect(0.08f, 0.45f, 0.39f, 0.79f),
                leftPivot = Offset(0.38f, 0.55f),
                rightRegion = Rect(0.52f, 0.44f, 0.90f, 0.77f),
                rightPivot = Offset(0.54f, 0.54f),
                flapAmplitudeDeg = 7.5f,
                flapFrequencyHz = 1.15f,
                isAirborneHover = false
            ),
            rearCoatColor = Color(0xFFC83D18),
            goldenLightingBoost = 1.15f,
            fireEmbersIntensity = 0.65f
        ),
        PetStage.ELITE to PetStageVisualSpec(
            species = PetSpeciesId.PHOENIX,
            stage = PetStage.ELITE,
            spriteRes = R.drawable.pet_phoenix_elite,
            headCenter = Offset(0.515f, 0.285f),
            neckY = 0.400f,
            chestCenter = Offset(0.505f, 0.545f),
            pawBaselineY = 0.905f,
            leftEye = Offset(0.520f, 0.280f),
            rightEye = null,
            eyeRadiusX = 0.022f,
            eyeRadiusY = 0.017f,
            eyelidFurColor = Color(0xFFC8341B),
            leftEarTip = Offset(0.425f, 0.165f),
            rightEarTip = Offset(0.520f, 0.185f),
            tailRig = PetTailRigSpec(
                region = Rect(0.11f, 0.62f, 0.62f, 0.96f),
                pivot = Offset(0.48f, 0.66f),
                tipOnRight = false
            ),
            wingRig = PetWingRigSpec(
                leftRegion = Rect(0.05f, 0.15f, 0.46f, 0.72f),
                leftPivot = Offset(0.45f, 0.46f),
                rightRegion = Rect(0.55f, 0.24f, 0.95f, 0.76f),
                rightPivot = Offset(0.56f, 0.45f),
                flapAmplitudeDeg = 9.0f,
                flapFrequencyHz = 1.05f,
                isAirborneHover = false
            ),
            rearCoatColor = Color(0xFFB52512),
            goldenLightingBoost = 1.25f,
            fireEmbersIntensity = 0.95f
        ),
        PetStage.LEGENDARY to PetStageVisualSpec(
            species = PetSpeciesId.PHOENIX,
            stage = PetStage.LEGENDARY,
            spriteRes = R.drawable.pet_phoenix_legendary,
            headCenter = Offset(0.565f, 0.295f),
            neckY = 0.385f,
            chestCenter = Offset(0.560f, 0.510f),
            pawBaselineY = 0.935f,
            leftEye = Offset(0.574f, 0.293f),
            rightEye = null,
            eyeRadiusX = 0.021f,
            eyeRadiusY = 0.016f,
            eyelidFurColor = Color(0xFFD6451E),
            leftEarTip = Offset(0.455f, 0.245f),
            rightEarTip = Offset(0.535f, 0.235f),
            tailRig = PetTailRigSpec(
                region = Rect(0.18f, 0.57f, 0.89f, 0.96f),
                pivot = Offset(0.52f, 0.58f),
                tipOnRight = false
            ),
            wingRig = PetWingRigSpec(
                leftRegion = Rect(0.08f, 0.08f, 0.51f, 0.58f),
                leftPivot = Offset(0.50f, 0.44f),
                rightRegion = Rect(0.58f, 0.04f, 0.94f, 0.52f),
                rightPivot = Offset(0.60f, 0.42f),
                flapAmplitudeDeg = 12.5f,
                flapFrequencyHz = 1.38f,
                isAirborneHover = true
            ),
            rearCoatColor = Color(0xFFDC4F18),
            goldenLightingBoost = 1.42f,
            fireEmbersIntensity = 1.35f
        )
    )

    private val wolfSpecs: Map<PetStage, PetStageVisualSpec> = mapOf(
        PetStage.BABY to PetStageVisualSpec(
            species = PetSpeciesId.WOLF,
            stage = PetStage.BABY,
            spriteRes = R.drawable.pet_wolf_baby,
            headCenter = Offset(0.605f, 0.475f),
            neckY = 0.600f,
            chestCenter = Offset(0.575f, 0.760f),
            pawBaselineY = 0.955f,
            leftEye = Offset(0.556f, 0.478f),
            rightEye = Offset(0.665f, 0.448f),
            eyeRadiusX = 0.024f,
            eyeRadiusY = 0.020f,
            eyelidFurColor = Color(0xFF9E9FA4),
            leftEarTip = Offset(0.452f, 0.348f),
            rightEarTip = Offset(0.662f, 0.296f),
            tailRig = PetTailRigSpec(
                region = Rect(0.25f, 0.81f, 0.43f, 0.96f),
                pivot = Offset(0.41f, 0.87f),
                tipOnRight = false
            ),
            rearCoatColor = Color(0xFF7D828B),
            goldenLightingBoost = 1.05f,
            lavenderEnergyIntensity = 0f,
            supportsQuadrupedWalk = false
        ),
        PetStage.YOUNG to PetStageVisualSpec(
            species = PetSpeciesId.WOLF,
            stage = PetStage.YOUNG,
            spriteRes = R.drawable.pet_wolf_young,
            headCenter = Offset(0.310f, 0.345f),
            neckY = 0.485f,
            chestCenter = Offset(0.340f, 0.620f),
            pawBaselineY = 0.952f,
            leftEye = Offset(0.264f, 0.340f),
            rightEye = Offset(0.365f, 0.340f),
            eyeRadiusX = 0.020f,
            eyeRadiusY = 0.015f,
            eyelidFurColor = Color(0xFF969492),
            leftEarTip = Offset(0.212f, 0.175f),
            rightEarTip = Offset(0.415f, 0.175f),
            tailRig = PetTailRigSpec(
                region = Rect(0.70f, 0.56f, 0.88f, 0.78f),
                pivot = Offset(0.70f, 0.58f),
                tipOnRight = true
            ),
            rearCoatColor = Color(0xFF73767C),
            goldenLightingBoost = 1.12f,
            lavenderEnergyIntensity = 0f,
            supportsQuadrupedWalk = true
        ),
        PetStage.ELITE to PetStageVisualSpec(
            species = PetSpeciesId.WOLF,
            stage = PetStage.ELITE,
            spriteRes = R.drawable.pet_wolf_elite,
            headCenter = Offset(0.270f, 0.285f),
            neckY = 0.415f,
            chestCenter = Offset(0.285f, 0.545f),
            pawBaselineY = 0.955f,
            leftEye = Offset(0.228f, 0.275f),
            rightEye = Offset(0.316f, 0.275f),
            eyeRadiusX = 0.017f,
            eyeRadiusY = 0.013f,
            eyelidFurColor = Color(0xFF8C8D92),
            leftEarTip = Offset(0.195f, 0.105f),
            rightEarTip = Offset(0.362f, 0.105f),
            tailRig = PetTailRigSpec(
                region = Rect(0.68f, 0.58f, 0.86f, 0.90f),
                pivot = Offset(0.69f, 0.60f),
                tipOnRight = true
            ),
            rearCoatColor = Color(0xFF5D6068),
            goldenLightingBoost = 1.18f,
            lavenderEnergyIntensity = 0f,
            supportsQuadrupedWalk = true
        ),
        PetStage.LEGENDARY to PetStageVisualSpec(
            species = PetSpeciesId.WOLF,
            stage = PetStage.LEGENDARY,
            spriteRes = R.drawable.pet_wolf_legendary,
            headCenter = Offset(0.305f, 0.240f),
            neckY = 0.365f,
            chestCenter = Offset(0.285f, 0.520f),
            pawBaselineY = 0.955f,
            leftEye = Offset(0.272f, 0.216f),
            rightEye = Offset(0.354f, 0.220f),
            eyeRadiusX = 0.017f,
            eyeRadiusY = 0.013f,
            eyelidFurColor = Color(0xFFA7A2B4),
            leftEarTip = Offset(0.215f, 0.085f),
            rightEarTip = Offset(0.356f, 0.092f),
            tailRig = PetTailRigSpec(
                region = Rect(0.62f, 0.53f, 0.94f, 0.95f),
                pivot = Offset(0.76f, 0.54f),
                tipOnRight = true
            ),
            rearCoatColor = Color(0xFF7B6F99),
            capeTrimColor = Color(0xFFD8B4FE),
            goldenLightingBoost = 1.28f,
            lavenderEnergyIntensity = 1.0f,
            supportsQuadrupedWalk = true
        )
    )

    fun visualSpecFor(species: PetSpeciesId, stage: PetStage): PetStageVisualSpec? = when (species) {
        PetSpeciesId.CAT -> catSpecs[stage]
        PetSpeciesId.PHOENIX -> phoenixSpecs[stage]
        PetSpeciesId.WOLF -> wolfSpecs[stage]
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

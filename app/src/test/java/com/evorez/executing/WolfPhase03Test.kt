package com.evorez.executing

import androidx.compose.ui.geometry.Offset
import com.evorez.executing.domain.rewards.PetCatalog
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.ui.rewards.PET_MESH_COLS
import com.evorez.executing.ui.rewards.PET_MESH_ROWS
import com.evorez.executing.ui.rewards.PET_MESH_VERTEX_COUNT
import com.evorez.executing.ui.rewards.PetAnimState
import com.evorez.executing.ui.rewards.PetAnimationController
import com.evorez.executing.ui.rewards.PetRenderBackend
import com.evorez.executing.ui.rewards.PetRigSample
import com.evorez.executing.ui.rewards.PetStageAssetRegistry
import com.evorez.executing.ui.rewards.computePetSkeletalMesh
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs

class WolfPhase03Test {

    @Test
    fun wolfPreservesPremiumEntitlementAndFourStageProgression() {
        val wolfSpec = PetCatalog.specFor(PetSpeciesId.WOLF)
        assertThat(wolfSpec.isFree).isFalse()
        assertThat(wolfSpec.isImplemented).isTrue()
        assertThat(wolfSpec.stages.map { it.stage }).containsExactly(
            PetStage.BABY,
            PetStage.YOUNG,
            PetStage.ELITE,
            PetStage.LEGENDARY
        ).inOrder()
        assertThat(PetStage.BABY.minBestStreak).isEqualTo(0)
        assertThat(PetStage.YOUNG.minBestStreak).isEqualTo(7)
        assertThat(PetStage.ELITE.minBestStreak).isEqualTo(30)
        assertThat(PetStage.LEGENDARY.minBestStreak).isEqualTo(90)
    }

    @Test
    fun assetRegistry_registersAllFourWolfStages_withEyesEarsTailWalkAndLegendaryLavender() {
        PetStage.entries.forEach { stage ->
            val spec = PetStageAssetRegistry.visualSpecFor(PetSpeciesId.WOLF, stage)
            assertThat(spec).isNotNull()
            requireNotNull(spec)
            assertThat(spec.spriteRes).isNotEqualTo(0)
            val rightEye = requireNotNull(spec.rightEye)
            assertThat(spec.leftEye.x).isLessThan(rightEye.x)
            assertThat(spec.leftEarTip.y).isLessThan(spec.leftEye.y)
            assertThat(spec.rightEarTip.y).isLessThan(rightEye.y)
            assertThat(spec.pawBaselineY).isAtLeast(0.90f)
            assertThat(spec.tailRig.region.width).isGreaterThan(0.15f)
            assertThat(spec.wingRig).isNull()

            if (stage == PetStage.BABY) {
                assertThat(spec.supportsQuadrupedWalk).isFalse()
            } else {
                assertThat(spec.supportsQuadrupedWalk).isTrue()
            }

            if (stage == PetStage.LEGENDARY) {
                assertThat(spec.lavenderEnergyIntensity).isGreaterThan(0.5f)
            } else {
                assertThat(spec.lavenderEnergyIntensity).isEqualTo(0f)
            }

            val status = PetStageAssetRegistry.backendStatusFor(PetSpeciesId.WOLF, stage)
            assertThat(status.backend).isEqualTo(PetRenderBackend.PHOTOREALISTIC_2D_FALLBACK)
            assertThat(status.blockerReason).isNotEmpty()
        }
    }

    @Test
    fun skeletalMesh_supportsQuadrupedWalkingHowlingTailAndHeadTracking() {
        val eliteSpec = PetStageAssetRegistry.visualSpecFor(PetSpeciesId.WOLF, PetStage.ELITE)!!
        val neutral = FloatArray(PET_MESH_VERTEX_COUNT * 2)
        val walking = FloatArray(PET_MESH_VERTEX_COUNT * 2)
        val howling = FloatArray(PET_MESH_VERTEX_COUNT * 2)

        computePetSkeletalMesh(
            spec = eliteSpec,
            rig = PetRigSample(timeSec = 0f),
            drawLeft = 0f,
            drawTop = 0f,
            drawW = 840f,
            drawH = 920f,
            density = 3f,
            outVerts = neutral
        )

        computePetSkeletalMesh(
            spec = eliteSpec,
            rig = PetRigSample(
                timeSec = 0.25f,
                walkMix = 1.0f,
                tailSwayDeg = 12f
            ),
            drawLeft = 0f,
            drawTop = 0f,
            drawW = 840f,
            drawH = 920f,
            density = 3f,
            outVerts = walking
        )

        computePetSkeletalMesh(
            spec = eliteSpec,
            rig = PetRigSample(
                timeSec = 0.25f,
                howlMix = 1.0f,
                headLeanDeg = -19.5f,
                lookOffset = Offset(0.2f, -0.3f)
            ),
            drawLeft = 0f,
            drawTop = 0f,
            drawW = 840f,
            drawH = 920f,
            density = 3f,
            outVerts = howling
        )

        // Lower leg/paw region moves horizontally & lifts during quadruped walking
        val legRow = PET_MESH_ROWS - 2
        val legCol = (eliteSpec.chestCenter.x * PET_MESH_COLS).toInt()
        val legIdx = (legRow * (PET_MESH_COLS + 1) + legCol) * 2
        assertThat(abs(walking[legIdx] - neutral[legIdx]) + abs(walking[legIdx + 1] - neutral[legIdx + 1])).isGreaterThan(2f)

        // Head rises upward during skyward howl
        val headRow = (eliteSpec.headCenter.y * PET_MESH_ROWS).toInt()
        val headCol = (eliteSpec.headCenter.x * PET_MESH_COLS).toInt()
        val headIdx = (headRow * (PET_MESH_COLS + 1) + headCol) * 2
        assertThat(howling[headIdx + 1]).isLessThan(neutral[headIdx + 1] - 4f)
    }

    @Test
    fun animationController_supportsWalkHowlSleepAndEvolution() {
        val controller = PetAnimationController()

        controller.triggerWalk()
        assertThat(controller.animState).isEqualTo(PetAnimState.WALK)
        repeat(15) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.walkMix).isGreaterThan(0.25f)

        controller.triggerHowl()
        assertThat(controller.animState).isEqualTo(PetAnimState.HOWL)
        repeat(15) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.howlMix).isGreaterThan(0.35f)
        assertThat(controller.eyeOpenness).isLessThan(0.85f)

        controller.setManualSleep(true)
        repeat(20) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.curlSleepMix).isGreaterThan(0.4f)

        controller.setManualSleep(false)
        controller.triggerEvolution(PetStage.LEGENDARY)
        assertThat(controller.animState).isEqualTo(PetAnimState.EVOLVE)
        controller.step(0.5f, reducedMotion = false)
        assertThat(controller.evolveProgress).isGreaterThan(0f)
    }
}

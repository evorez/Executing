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

class GingerCatPhase01Test {

    @Test
    fun catAndAllFourStages_remainFreeWithUnchangedProgression() {
        val catSpec = PetCatalog.specFor(PetSpeciesId.CAT)
        assertThat(catSpec.isFree).isTrue()
        assertThat(catSpec.isImplemented).isTrue()
        assertThat(catSpec.stages.map { it.stage }).containsExactly(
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
    fun assetRegistry_registersAllFourCatStagesOnly_withValidRigAnchorsAndFallbackStatus() {
        PetStage.entries.forEach { stage ->
            val spec = PetStageAssetRegistry.visualSpecFor(PetSpeciesId.CAT, stage)
            assertThat(spec).isNotNull()
            requireNotNull(spec)
            assertThat(spec.spriteRes).isNotEqualTo(0)
            assertThat(spec.leftEye.x).isGreaterThan(0.2f)
            val rightEye = requireNotNull(spec.rightEye)
            assertThat(spec.leftEye.x).isLessThan(rightEye.x)
            assertThat(rightEye.x).isLessThan(0.8f)
            assertThat(spec.leftEarTip.y).isLessThan(spec.leftEye.y)
            assertThat(spec.rightEarTip.y).isLessThan(rightEye.y)
            assertThat(spec.pawBaselineY).isAtLeast(0.85f)
            assertThat(spec.tailRig.region.width).isGreaterThan(0.15f)

            val status = PetStageAssetRegistry.backendStatusFor(PetSpeciesId.CAT, stage)
            assertThat(status.backend).isEqualTo(PetRenderBackend.PHOTOREALISTIC_2D_FALLBACK)
            assertThat(status.blockerReason).isNotEmpty()
        }

        // Remaining unmigrated species stay on their legacy canvas until later phases
        listOf(
            PetSpeciesId.KITSUNE,
            PetSpeciesId.DRAGON,
            PetSpeciesId.WOLF,
            PetSpeciesId.PANDA
        ).forEach { other ->
            PetStage.entries.forEach { stage ->
                assertThat(PetStageAssetRegistry.visualSpecFor(other, stage)).isNull()
            }
        }
    }

    @Test
    fun skeletalMesh_anchorsPawsAndDeformsHeadEarsTailAndStretch() {
        val spec = PetStageAssetRegistry.visualSpecFor(PetSpeciesId.CAT, PetStage.ELITE)!!
        val neutral = FloatArray(PET_MESH_VERTEX_COUNT * 2)
        val deformed = FloatArray(PET_MESH_VERTEX_COUNT * 2)

        computePetSkeletalMesh(
            spec = spec,
            rig = PetRigSample(),
            drawLeft = 0f,
            drawTop = 0f,
            drawW = 840f,
            drawH = 920f,
            density = 3f,
            outVerts = neutral
        )

        computePetSkeletalMesh(
            spec = spec,
            rig = PetRigSample(
                breathPhase = 1.1f,
                tailSwayDeg = 12f,
                tailTipLagDeg = 14f,
                leftEarTwitchDeg = 10f,
                lookOffset = Offset(0.8f, -0.4f),
                stretchMix = 0.8f
            ),
            drawLeft = 0f,
            drawTop = 0f,
            drawW = 840f,
            drawH = 920f,
            density = 3f,
            outVerts = deformed
        )

        // Bottom paw row (row == PET_MESH_ROWS) stays anchored vertically at pawBaselineY
        val pawRowStart = PET_MESH_ROWS * (PET_MESH_COLS + 1) * 2
        val pawCenterOffset = pawRowStart + (PET_MESH_COLS / 2) * 2
        assertThat(abs(deformed[pawCenterOffset + 1] - neutral[pawCenterOffset + 1])).isLessThan(0.5f)

        // Tail region moves noticeably horizontally
        val tailRow = (spec.tailRig.region.top * PET_MESH_ROWS).toInt().coerceIn(0, PET_MESH_ROWS) + 2
        val tailCol = ((spec.tailRig.region.left + spec.tailRig.region.right) * 0.5f * PET_MESH_COLS).toInt()
        val tailIdx = (tailRow * (PET_MESH_COLS + 1) + tailCol) * 2
        assertThat(abs(deformed[tailIdx] - neutral[tailIdx])).isGreaterThan(1.5f)

        // Head center shifts horizontally with lookOffset
        val headRow = (spec.headCenter.y * PET_MESH_ROWS).toInt()
        val headCol = (spec.headCenter.x * PET_MESH_COLS).toInt()
        val headIdx = (headRow * (PET_MESH_COLS + 1) + headCol) * 2
        assertThat(deformed[headIdx]).isGreaterThan(neutral[headIdx] + 2f)
    }

    @Test
    fun animationController_supportsAllPhase01Transitions() {
        val controller = PetAnimationController()

        controller.triggerStretch()
        assertThat(controller.animState).isEqualTo(PetAnimState.STRETCH)
        repeat(20) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.stretchMix).isGreaterThan(0.2f)

        controller.triggerSlowBlink()
        assertThat(controller.animState).isEqualTo(PetAnimState.SLOW_BLINK)
        repeat(24) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.eyeOpenness).isLessThan(0.6f)

        controller.setManualSleep(true)
        assertThat(controller.isManualSleep).isTrue()
        repeat(20) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.curlSleepMix).isGreaterThan(0.4f)
        assertThat(controller.eyeOpenness).isLessThan(0.15f)

        controller.setManualSleep(false)
        controller.triggerTaskDone()
        assertThat(controller.animState).isEqualTo(PetAnimState.TASK_DONE)
        repeat(10) { controller.step(0.03f, reducedMotion = false) }

        controller.triggerEvolution(PetStage.LEGENDARY)
        assertThat(controller.animState).isEqualTo(PetAnimState.EVOLVE)
        controller.step(0.5f, reducedMotion = false)
        assertThat(controller.evolveProgress).isGreaterThan(0f)
    }
}

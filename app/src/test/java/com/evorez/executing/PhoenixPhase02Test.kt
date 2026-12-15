package com.evorez.executing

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

class PhoenixPhase02Test {

    @Test
    fun phoenixPreservesPremiumEntitlementAndFourStageProgression() {
        val phoenixSpec = PetCatalog.specFor(PetSpeciesId.PHOENIX)
        assertThat(phoenixSpec.isFree).isFalse()
        assertThat(phoenixSpec.isImplemented).isTrue()
        assertThat(phoenixSpec.stages.map { it.stage }).containsExactly(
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
    fun assetRegistry_registersAllFourPhoenixStages_withWingRigsFireAndFallbackStatus() {
        var prevFire = 0f
        PetStage.entries.forEach { stage ->
            val spec = PetStageAssetRegistry.visualSpecFor(PetSpeciesId.PHOENIX, stage)
            assertThat(spec).isNotNull()
            requireNotNull(spec)
            assertThat(spec.spriteRes).isNotEqualTo(0)
            assertThat(spec.wingRig).isNotNull()
            assertThat(spec.fireEmbersIntensity).isGreaterThan(prevFire)
            prevFire = spec.fireEmbersIntensity
            assertThat(spec.tailRig.region.width).isGreaterThan(0.15f)

            val wingRig = requireNotNull(spec.wingRig)
            if (stage == PetStage.LEGENDARY) {
                assertThat(wingRig.isAirborneHover).isTrue()
            } else {
                assertThat(wingRig.isAirborneHover).isFalse()
            }

            val status = PetStageAssetRegistry.backendStatusFor(PetSpeciesId.PHOENIX, stage)
            assertThat(status.backend).isEqualTo(PetRenderBackend.PHOTOREALISTIC_2D_FALLBACK)
            assertThat(status.blockerReason).isNotEmpty()
        }
    }

    @Test
    fun skeletalMesh_articulatesWingsRufflesFeathersHoversAndTakesOff() {
        val eliteSpec = PetStageAssetRegistry.visualSpecFor(PetSpeciesId.PHOENIX, PetStage.ELITE)!!
        val neutral = FloatArray(PET_MESH_VERTEX_COUNT * 2)
        val flapping = FloatArray(PET_MESH_VERTEX_COUNT * 2)
        val takeOff = FloatArray(PET_MESH_VERTEX_COUNT * 2)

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
                timeSec = 0.24f,
                tailSwayDeg = 14f,
                tailTipLagDeg = 12f,
                featherRuffleMix = 0.9f
            ),
            drawLeft = 0f,
            drawTop = 0f,
            drawW = 840f,
            drawH = 920f,
            density = 3f,
            outVerts = flapping
        )

        computePetSkeletalMesh(
            spec = eliteSpec,
            rig = PetRigSample(
                timeSec = 0.24f,
                wingTakeOffMix = 1.0f
            ),
            drawLeft = 0f,
            drawTop = 0f,
            drawW = 840f,
            drawH = 920f,
            density = 3f,
            outVerts = takeOff
        )

        // Left & right wing tips articulate measurably during wingbeats
        val wingRig = eliteSpec.wingRig!!
        val lRow = ((wingRig.leftRegion.top + wingRig.leftRegion.bottom) * 0.5f * PET_MESH_ROWS).toInt()
        val lCol = ((wingRig.leftRegion.left + 0.08f) * PET_MESH_COLS).toInt()
        val lIdx = (lRow * (PET_MESH_COLS + 1) + lCol) * 2
        assertThat(abs(flapping[lIdx + 1] - neutral[lIdx + 1])).isGreaterThan(2f)

        val rRegion = wingRig.rightRegion!!
        val rRow = ((rRegion.top + rRegion.bottom) * 0.5f * PET_MESH_ROWS).toInt()
        val rCol = ((rRegion.right - 0.08f) * PET_MESH_COLS).toInt()
        val rIdx = (rRow * (PET_MESH_COLS + 1) + rCol) * 2
        assertThat(abs(flapping[rIdx + 1] - neutral[rIdx + 1])).isGreaterThan(2f)

        // Perched talons stay anchored while idle flapping, then lift upward during take-off
        val talonRow = PET_MESH_ROWS
        val talonCol = PET_MESH_COLS / 2
        val talonIdx = (talonRow * (PET_MESH_COLS + 1) + talonCol) * 2
        assertThat(abs(flapping[talonIdx + 1] - neutral[talonIdx + 1])).isLessThan(1.5f)
        assertThat(takeOff[talonIdx + 1]).isLessThan(neutral[talonIdx + 1] - 8f)
    }

    @Test
    fun legendaryHover_andControllerRuffleAndTakeOffTransitionsWork() {
        val legSpec = PetStageAssetRegistry.visualSpecFor(PetSpeciesId.PHOENIX, PetStage.LEGENDARY)!!
        val t0 = FloatArray(PET_MESH_VERTEX_COUNT * 2)
        val t1 = FloatArray(PET_MESH_VERTEX_COUNT * 2)

        computePetSkeletalMesh(legSpec, PetRigSample(timeSec = 0f), 0f, 0f, 840f, 920f, 3f, t0)
        computePetSkeletalMesh(legSpec, PetRigSample(timeSec = 0.28f), 0f, 0f, 840f, 920f, 3f, t1)

        val centerIdx = ((PET_MESH_ROWS / 2) * (PET_MESH_COLS + 1) + (PET_MESH_COLS / 2)) * 2
        assertThat(abs(t1[centerIdx + 1] - t0[centerIdx + 1])).isGreaterThan(2f)

        val controller = PetAnimationController()
        controller.triggerFeatherRuffle()
        assertThat(controller.animState).isEqualTo(PetAnimState.PAW_LICK)
        repeat(15) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.featherRuffleMix).isGreaterThan(0.25f)

        controller.triggerWingTakeOff()
        assertThat(controller.animState).isEqualTo(PetAnimState.TASK_DONE)
        repeat(15) { controller.step(0.03f, reducedMotion = false) }
        assertThat(controller.wingTakeOffMix).isGreaterThan(0.4f)

        controller.triggerEvolution(PetStage.LEGENDARY)
        assertThat(controller.animState).isEqualTo(PetAnimState.EVOLVE)
        controller.step(0.5f, reducedMotion = false)
        assertThat(controller.evolveProgress).isGreaterThan(0f)
    }
}

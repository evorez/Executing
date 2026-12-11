package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.ui.navigation.NavPhysics
import org.junit.Test

class NavPhysicsTest {

    @Test
    fun `drag delta tracks continuously and clamps within valid tab bounds`() {
        val tabWidth = 200f
        val moved = NavPhysics.applyDragDelta(currentPosition = 0f, deltaPx = 150f, tabWidthPx = tabWidth, tabCount = 4)
        assertThat(moved).isWithin(0.001f).of(0.75f)

        val clampedMin = NavPhysics.applyDragDelta(currentPosition = 0.2f, deltaPx = -300f, tabWidthPx = tabWidth, tabCount = 4)
        assertThat(clampedMin).isEqualTo(0f)

        val clampedMax = NavPhysics.applyDragDelta(currentPosition = 2.8f, deltaPx = 400f, tabWidthPx = tabWidth, tabCount = 4)
        assertThat(clampedMax).isEqualTo(3f)
    }

    @Test
    fun `velocity-aware settling projects brisk flicks and snaps slow releases`() {
        val tabWidth = 200f
        // Slow release near tab 1 -> snaps to 1
        assertThat(NavPhysics.resolveReleaseTargetTab(0.8f, 10f, tabWidth, 4)).isEqualTo(1)
        // Brisk rightward flick from 0.35 -> advances to tab 1
        assertThat(NavPhysics.resolveReleaseTargetTab(0.35f, 900f, tabWidth, 4)).isEqualTo(1)
        // Rapid reversal leftward from 1.6 -> returns to 1
        assertThat(NavPhysics.resolveReleaseTargetTab(1.6f, -900f, tabWidth, 4)).isEqualTo(1)
    }
}

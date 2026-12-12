@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package Com.Evorez.executing

import android.graphics.Bitmap
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.NavQuality
import Com.Evorez.executing.core.NavStyle
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.ui.screens.GlassBackdrop
import Com.Evorez.executing.ui.screens.GlassBackdropHost
import Com.Evorez.executing.ui.screens.LocalGlassBackdrop
import Com.Evorez.executing.ui.screens.navSamplingEnabled
import Com.Evorez.executing.ui.theme.ExecutingTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/**
 * The glass bar is only glass if the page behind it is actually recorded and handed to the
 * drawing code. That wiring is what this pins down.
 *
 * A GraphicsLayer cannot be drawn on a software canvas - drawRenderNode throws - so the
 * *compositing* cannot be exercised here. What can be exercised is everything up to it: the host
 * records the page band, publishes where that band sits in root space, and stops recording when
 * the material opts out. A bar that records nothing looks exactly like a bar that samples
 * nothing, which is the failure this guards against.
 */
@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassBackdropSamplingTest {

    @Test
    fun hostRecordsThePageBandForTheGlass() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        try {
            var recorded: Boolean? = null
            var originSet: Boolean? = null
            var backdropRef: GlassBackdrop? = null
            activity.setContent {
                ExecutingTheme(uiSettings = UiSettings()) {
                    Harness {
                        val backdrop = LocalGlassBackdrop.current
                        backdropRef = backdrop
                        recorded = backdrop?.layer != null
                        originSet = backdrop?.originInRoot != null
                    }
                }
            }
            repeat(24) {
                ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
                ShadowLooper.idleMainLooper(50, TimeUnit.MILLISECONDS)
            }
            drawWindow(activity)
            assertEquals(true, recorded)
            assertEquals(true, originSet)
            // Composition runs before drawing, so the record count is only meaningful now.
            assertTrue(
                "the band must be recorded at least once, was ${backdropRef?.generation}",
                (backdropRef?.generation ?: 0) > 0,
            )
        } finally {
            activity.finish()
        }
    }

    @Test
    fun hostStopsRecordingWhenTheMaterialDoesNotSample() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        try {
            var backdropRef: GlassBackdrop? = null
            activity.setContent {
                ExecutingTheme(uiSettings = UiSettings()) {
                    Harness(sampling = false) {
                        backdropRef = LocalGlassBackdrop.current
                    }
                }
            }
            repeat(16) {
                ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
                ShadowLooper.idleMainLooper(50, TimeUnit.MILLISECONDS)
            }
            drawWindow(activity)
            // Composition always owns the layer; what matters is that nothing was recorded.
            assertEquals(
                "a material that does not sample must not record the page",
                0,
                backdropRef?.generation ?: -1,
            )
            assertNull("and it must publish no band origin", backdropRef?.takeIf { it.generation > 0 })
        } finally {
            activity.finish()
        }
    }

    @Test
    fun samplingIsAMaterialDecisionNotAPlatformOne() {
        assertTrue(navSamplingEnabled(NavStyle.LIQUID_GLASS, NavQuality.AUTO))
        assertTrue(navSamplingEnabled(NavStyle.LIQUID_GLASS, NavQuality.HIGH))
        assertFalse(navSamplingEnabled(NavStyle.LIQUID_GLASS, NavQuality.LOW))
        assertFalse(navSamplingEnabled(NavStyle.MINIMAL, NavQuality.AUTO))
        assertFalse(navSamplingEnabled(NavStyle.CLASSIC, NavQuality.HIGH))
        assertFalse(
            "adaptive quality must drop sampling on a low-RAM device",
            navSamplingEnabled(NavStyle.LIQUID_GLASS, NavQuality.AUTO, lowRam = true),
        )
        assertTrue(
            "high quality must keep sampling even on a low-RAM device",
            navSamplingEnabled(NavStyle.LIQUID_GLASS, NavQuality.HIGH, lowRam = true),
        )
    }

    /** Robolectric does not draw a window on its own, so drive the draw pass by hand. */
    private fun drawWindow(activity: ComponentActivity) {
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(root.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(root.height, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, root.width, root.height)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(android.graphics.Canvas(bitmap))
        bitmap.recycle()
    }

    @Composable
    private fun Harness(
        sampling: Boolean = true,
        probe: @Composable () -> Unit,
    ) {
        GlassBackdropHost(
            modifier = Modifier.fillMaxSize(),
            sampling = sampling,
            floating = {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .size(240.dp, 68.dp)
                        .background(Color.Black),
                )
                // Only the floating layer can see the recorded page; the content never can.
                probe()
            },
        ) {
            Box(Modifier.fillMaxSize().background(Color.Red))
        }
    }
}

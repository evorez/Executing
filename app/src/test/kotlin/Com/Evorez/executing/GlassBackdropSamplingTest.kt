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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.ui.screens.GlassBackdropHost
import Com.Evorez.executing.ui.screens.LocalGlassBackdrop
import Com.Evorez.executing.ui.screens.drawGlassSample
import Com.Evorez.executing.ui.theme.ExecutingTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/**
 * The glass bar only looks like glass if it really composites the page behind it. That path used
 * to be gated behind a hardware canvas, so no automated test ever executed it and a dead bar
 * shipped looking correct in every report. This test drives the real host and the real sample
 * helper on a software canvas, where the frost is absent but the compositing still has to happen.
 */
@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassBackdropSamplingTest {

    @Test
    fun glassCompositesThePageBehindIt() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val red = Color(0xFFFF0000)
        val curtain = Color(0xFF000000)
        try {
            activity.setContent {
                ExecutingTheme(uiSettings = UiSettings()) {
                    SampleHarness(page = red, curtain = curtain)
                }
            }
            val root = activity.window.decorView
            repeat(24) {
                ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
                ShadowLooper.idleMainLooper(50, TimeUnit.MILLISECONDS)
            }
            root.measure(
                View.MeasureSpec.makeMeasureSpec(root.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(root.height, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, root.width, root.height)

            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(android.graphics.Canvas(bitmap))

            val density = (RuntimeEnvironment.getApplication() as ExecutingApplication)
                .resources.displayMetrics.density
            val w = 240 * density
            val h = 120 * density
            val left = (root.width - w) / 2f
            val top = root.height - h
            fun px(x: Float, y: Float): Int = bitmap.getPixel(
                x.toInt().coerceIn(0, bitmap.width - 1),
                y.toInt().coerceIn(0, bitmap.height - 1),
            )

            val inside = px(left + w / 2f, top + h / 2f)
            val above = px(root.width / 2f, top - 8f * density)
            val corner = px(left - 8f * density, top + h / 2f)

            assertEquals("the page behind must be red", red.toArgb(), above)
            assertEquals("outside the sample the curtain must stay black", curtain.toArgb(), corner)
            assertNotEquals(
                "the sample must composite the page over the curtain, not leave it black",
                curtain.toArgb(),
                inside,
            )
            assertEquals(
                "the composited sample must be the page colour",
                red.toArgb(),
                inside,
            )
        } finally {
            activity.finish()
        }
    }

    @Composable
    private fun SampleHarness(page: Color, curtain: Color) {
        var bounds by remember { mutableStateOf<Rect?>(null) }
        val boundsState = rememberUpdatedState(bounds)
        val backdrop = LocalGlassBackdrop.current
        GlassBackdropHost(
            modifier = Modifier.fillMaxSize(),
            sampling = true,
            floating = {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .size(240.dp, 120.dp)
                        .onGloballyPositioned { bounds = Rect(it.positionInRoot(), it.size.toSize()) }
                        .background(curtain)
                        .drawWithCache {
                            onDrawWithContent {
                                // Opaque curtain first, so a missing sample cannot be hidden by
                                // the page showing through it.
                                drawContent()
                                drawGlassSample(
                                    backdrop = backdrop,
                                    bounds = boundsState.value,
                                    effect = null,
                                )
                            }
                        },
                )
            },
        ) {
            Box(Modifier.fillMaxSize().background(page))
        }
    }
}

@file:OptIn(
    androidx.compose.ui.ExperimentalComposeUiApi::class,
    androidx.compose.ui.test.ExperimentalTestApi::class,
)

package com.executing.app

import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.os.SystemClock
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.dp
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.ui.components.EvoGeometry
import com.executing.app.ui.components.EvoNodeBounds
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.screens.MeeTubeBottomNavigation
import com.executing.app.ui.screens.EvoDestination
import com.executing.app.ui.screens.MeeTubeBackdropHost
import com.executing.app.ui.theme.ExecutingTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MeeTubeGlassScreenshotTest {
    @Test
    fun captureRestingAndDraggingGlass() {
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val visual = UiSettings(theme = UiTheme.EVOREZ_DARK, fontScale = 1f)
        val tick = mutableStateOf(0)
        runAndroidComposeUiTest<ComponentActivity> {
            mainClock.autoAdvance = false
            setContent {
                ExecutingTheme(uiSettings = visual) {
                var selected by remember { mutableStateOf(0) }
                val destinations = remember {
                    listOf(
                        EvoDestination("Today", LucideIcons.House),
                        EvoDestination("Habits", LucideIcons.ListChecks),
                        EvoDestination("Trackers", LucideIcons.ChartNoAxesColumnIncreasing),
                        EvoDestination("Review", LucideIcons.CalendarDays),
                    )
                }
                val ground = if (tick.value % 2 == 0) Color(0xFF0B0B0D) else Color(0xFF0C0C0F)
                Box(Modifier.fillMaxSize().background(ground)) {
                    MeeTubeBackdropHost(
                        floating = {
                            MeeTubeBottomNavigation(
                                destinations = destinations,
                                selected = selected,
                                onSelect = { selected = it },
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        },
                    ) {
                        Column(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(180.dp)
                                .padding(bottom = 88.dp),
                        ) {
                            repeat(3) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(20.dp)
                                        .background(if (it == 1) Color(0xFF3977C3) else Color(0xFFE3E3E3)),
                                )
                            }
                        }
                    }
                }
            }
            }
            val activity = checkNotNull(activity)
            val root = activity.findViewById<View>(android.R.id.content)
            fun idle(steps: Int) {
                repeat(steps) {
                    mainClock.advanceTimeBy(16)
                    waitForIdle()
                }
            }
            idle(12)
        val restingCapture = capture(activity, root, "nav-rest.png")
        // Regression: hardware backdrop recording must never make the page itself disappear.
        val contentPixel = restingCapture.getPixel(
            restingCapture.width / 2,
            (restingCapture.height * 0.8125f).toInt(), // centre of the 3977C3 test band
        )
        check(contentPixel == android.graphics.Color.rgb(0x39, 0x77, 0xC3)) {
            "hardware capture lost page content behind the backdrop: " +
                "pixel=%08x".format(contentPixel)
        }
        softwareCapture(root, "nav-rest-software.png")
        val nav = EvoGeometry.require("evo-bottom-nav")
        val restingLens = EvoGeometry.require("evo-nav-lens")
        check(
            restingLens.left >= nav.left && restingLens.right <= nav.right &&
                restingLens.top >= nav.top && restingLens.bottom <= nav.bottom
        ) { "resting lens indicator must stay inside the capsule: lens=$restingLens nav=$nav" }
        check(EvoGeometry.flag("evo-nav-state", "lens")) {
            "the single lens indicator must be visible while the bar is at rest"
        }
        val from = EvoGeometry.require("evo-nav-0")
        val to = EvoGeometry.require("evo-nav-2")
        val y = (from.top + from.bottom) / 2f
        var time = SystemClock.uptimeMillis()
        runOnUiThread {
            val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, (from.left + from.right) / 2f, y, 0)
            activity.dispatchTouchEvent(down)
            down.recycle()
        }
        idle(2)
        val start = (from.left + from.right) / 2f
        val end = (to.left + to.right) / 2f
        repeat(8) { step ->
            time += 16L
            val x = start + (end - start) * (step + 1) / 8f
            runOnUiThread {
                val move = MotionEvent.obtain(time, time, MotionEvent.ACTION_MOVE, x, y, 0)
                activity.dispatchTouchEvent(move)
                move.recycle()
            }
            idle(1)
        }
        runOnUiThread { tick.value++ }
        idle(12)
        var lens = EvoGeometry.bounds("evo-nav-lens")
        var lensAttempts = 0
        while (lens == null && lensAttempts < 12) {
            idle(2)
            lens = EvoGeometry.bounds("evo-nav-lens")
            lensAttempts++
        }
        val diagnostics = "lens=${EvoGeometry.flag("evo-nav-state", "lens")} " +
            "dragStart=${EvoGeometry.flag("evo-nav-state", "dragStart")} " +
            "afterStart=${EvoGeometry.flag("evo-nav-state", "lensAfterStart")} " +
            "dragging=${EvoGeometry.flag("evo-nav-state", "draggingAfterStart")} " +
            "move=${EvoGeometry.flag("evo-nav-state", "dragMove")} " +
            "end=${EvoGeometry.flag("evo-nav-state", "dragEnd")} " +
            "cancel=${EvoGeometry.flag("evo-nav-state", "dragCancel")} " +
            "reduced=${EvoGeometry.flag("evo-nav-state", "reducedMotion")} " +
            "sdk=${Build.VERSION.SDK_INT}"
        File("/tmp/nav-state.txt").writeText(diagnostics)
        val liveLens = checkNotNull(lens) { "expanded lens did not appear while dragging: $diagnostics" }
        check(liveLens.top < nav.top && liveLens.bottom > nav.bottom) {
            "expanded lens must escape the bar vertically: lens=$liveLens nav=$nav"
        }
        capture(activity, root, "nav-drag.png")
        softwareCapture(root, "nav-drag-software.png")
        val lensBounds = "lens=$liveLens nav=$nav"
        val rootLocation = IntArray(2).also { root.getLocationOnScreen(it) }
        File("/tmp/nav-state.txt").writeText(
            "lens=${EvoGeometry.flag("evo-nav-state", "lens")} " +
                    "lit2=${EvoGeometry.flag("evo-nav-2", "lit")} " +
                "sdk=${Build.VERSION.SDK_INT} " +
                "reduced=${EvoGeometry.flag("evo-nav-state", "reducedMotion")} " +
                "track=${EvoGeometry.flag("evo-nav-state", "track")} " +
                "dragStart=${EvoGeometry.flag("evo-nav-state", "dragStart")} " +
                "tap=${EvoGeometry.flag("evo-nav-state", "tap")} " +
                "pillShader=${EvoGeometry.flag("evo-shader", "pill")} " +
                "lensShader=${EvoGeometry.flag("evo-shader", "lens")}\n" +
                "root=${root.width}x${root.height} at=${rootLocation.toList()} nav=$nav from=$from to=$to y=$y " +
                "$lensBounds",
        )
        runOnUiThread {
            val up = MotionEvent.obtain(time, time + 16L, MotionEvent.ACTION_UP, end, y, 0)
            activity.dispatchTouchEvent(up)
            up.recycle()
        }
        idle(12)
        val tapTarget = EvoGeometry.require("evo-nav-2")
        val tapX = (tapTarget.left + tapTarget.right) / 2f
        val tapY = (tapTarget.top + tapTarget.bottom) / 2f
        runOnUiThread {
            val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, tapX, tapY, 0)
            activity.dispatchTouchEvent(down)
            down.recycle()
        }
        idle(2)
        runOnUiThread {
            val up = MotionEvent.obtain(time, time + 16L, MotionEvent.ACTION_UP, tapX, tapY, 0)
            activity.dispatchTouchEvent(up)
            up.recycle()
        }
        idle(12)
        softwareCapture(root, "nav-tap-software.png")
        File("/tmp/nav-state.txt").appendText(
            "afterTap lens=${EvoGeometry.flag("evo-nav-state", "lens")} " +
                    "lit0=${EvoGeometry.flag("evo-nav-0", "lit")} " +
                "lit2=${EvoGeometry.flag("evo-nav-2", "lit")} " +
                "tap=${EvoGeometry.flag("evo-nav-state", "tap")} " +
                "hoveredNull=${EvoGeometry.flag("evo-nav-state", "hoveredNull")} " +
                "hovered0=${EvoGeometry.flag("evo-nav-state", "hovered0")} " +
                "hovered2=${EvoGeometry.flag("evo-nav-state", "hovered2")}",
        )
        for (i in 0 until 4) {
            File("/tmp/nav-state.txt").appendText(
                " tap$i=${EvoGeometry.flag("evo-nav-state", "tap$i")}" +
                    " selected$i=${EvoGeometry.flag("evo-nav-state", "selected$i")}" +
                    " root$i=${EvoGeometry.flag("root-state", "tab$i")}" +
                    " rootSelected$i=${EvoGeometry.flag("root-state", "selected$i")}" +
                    " param$i=${EvoGeometry.flag("evo-nav-state", "param$i")}" +
                    " pill$i=${EvoGeometry.flag("evo-nav-state", "pill$i")}\n",
            )
        }

        // Regression: on every tab the selected icon and label must be painted in front of
        // the lens in the composited frame. An opaque selection capsule hides both.
        for (index in 0 until 4) {
            val target = EvoGeometry.require("evo-nav-$index")
            val x = (target.left + target.right) / 2f
            val y = (target.top + target.bottom) / 2f
            runOnUiThread {
                val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, y, 0)
                activity.dispatchTouchEvent(down)
                down.recycle()
            }
            idle(2)
            runOnUiThread {
                val up = MotionEvent.obtain(time, time + 16L, MotionEvent.ACTION_UP, x, y, 0)
                activity.dispatchTouchEvent(up)
                up.recycle()
            }
            idle(12)
            val shot = capture(activity, root, "nav-tab$index.png")
            val visible = brightPixels(shot, EvoGeometry.require("evo-nav-$index"))
            check(visible > 40) {
                "selected tab $index icon/label is obscured by the selection lens: " +
                    "$visible bright pixels"
            }
        }
        }
    }

    private fun brightPixels(bitmap: Bitmap, bounds: EvoNodeBounds): Int {
        var count = 0
        val left = bounds.left.toInt().coerceIn(0, bitmap.width - 1)
        val right = bounds.right.toInt().coerceIn(0, bitmap.width - 1)
        val top = bounds.top.toInt().coerceIn(0, bitmap.height - 1)
        val bottom = bounds.bottom.toInt().coerceIn(0, bitmap.height - 1)
        for (y in top..bottom) {
            for (x in left..right) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.red(pixel) > 200 &&
                    android.graphics.Color.green(pixel) > 200 &&
                    android.graphics.Color.blue(pixel) > 200
                ) {
                    count++
                }
            }
        }
        return count
    }

    private fun softwareCapture(root: View, name: String) {
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(android.graphics.Canvas(bitmap))
        val file = File("/tmp", name)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        file.copyTo(File(System.getenv("GITHUB_WORKSPACE") ?: ".", name), overwrite = true)
    }

    private fun capture(activity: ComponentActivity, root: View, name: String): Bitmap {
        val file = File("/tmp", name)
        val workspaceCopy = File(System.getenv("GITHUB_WORKSPACE") ?: ".", name)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        val latch = CountDownLatch(1)
        var status = -1
        activity.runOnUiThread {
            PixelCopy.request(
                activity.window,
                bitmap,
                { result ->
                    status = result
                    latch.countDown()
                },
                Handler(Looper.getMainLooper()),
            )
        }
        repeat(30) {
            if (latch.count == 0L) return@repeat
            shadowOf(Looper.getMainLooper()).idleFor(20, TimeUnit.MILLISECONDS)
        }
        latch.await(100, TimeUnit.MILLISECONDS)
        if (status == PixelCopy.SUCCESS) {
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.copyTo(workspaceCopy, overwrite = true)
        } else {
            // Keep a geometry fallback even when the host cannot expose a hardware frame.
            root.draw(android.graphics.Canvas(bitmap))
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.copyTo(workspaceCopy, overwrite = true)
            val statusFile = File("/tmp", name.replace(".png", "-pixelcopy-status.txt"))
            statusFile.writeText("PixelCopy status $status")
            statusFile.copyTo(File(System.getenv("GITHUB_WORKSPACE") ?: ".", statusFile.name), overwrite = true)
        }
        check(file.exists() && file.length() > 0L) { "capture was not written: ${file.absolutePath}" }
        // A software fallback would hide exactly the hardware-layer regression this
        // suite exists to catch, so insist on a real composited frame.
        check(status == PixelCopy.SUCCESS) { "PixelCopy failed with status $status" }
        return bitmap
    }
}

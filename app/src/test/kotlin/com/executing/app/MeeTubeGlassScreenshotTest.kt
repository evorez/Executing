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

/**
 * Robolectric only draws when something asks it to, so the geometry the lens records during its
 * draw is only current after a draw. Any measurement of the lens has to draw first.
 */
private fun drawOnce(root: View) {
    androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync {
        val bitmap = Bitmap.createBitmap(root.width.coerceAtLeast(1), root.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        root.draw(android.graphics.Canvas(bitmap))
        bitmap.recycle()
    }
}

/** What the engine says it did, so a failure explains itself instead of pointing at pixels. */
private fun navState(): String =
    "dragStart=" + EvoGeometry.flag("evo-nav-state", "dragStart") +
        " dragging=" + EvoGeometry.flag("evo-nav-state", "draggingAfterStart") +
        " move=" + EvoGeometry.flag("evo-nav-state", "dragMove") +
        " end=" + EvoGeometry.flag("evo-nav-state", "dragEnd") +
        " cancel=" + EvoGeometry.flag("evo-nav-state", "dragCancel") +
        " lens=" + EvoGeometry.flag("evo-nav-state", "lens") +
        " grown=" + EvoGeometry.flag("evo-nav-state", "lensGrown") +
        " loopRan=" + EvoGeometry.flag("evo-nav-state", "dragLoopRan") +
        " reduced=" + EvoGeometry.flag("evo-nav-state", "reducedMotion")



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
        // Regression: the tabs themselves must never paint a second selection surface. Hold a
        // press on an unselected tab: only the lens may react, so that tab's own pixels have to
        // stay exactly as they were at rest. A Material ripple/state layer would brighten them.
        // The bubble sits on the selected tab and follows a touch, so this probe holds the
        // selected tab: any *additional* selection surface would still show up as a luma change.
        val heldTab = EvoGeometry.require("evo-nav-0")
        val heldX = (heldTab.left + heldTab.right) / 2f
        val heldY = (heldTab.top + heldTab.bottom) / 2f
        val heldTime = SystemClock.uptimeMillis()
        runOnUiThread {
            val down = MotionEvent.obtain(heldTime, heldTime, MotionEvent.ACTION_DOWN, heldX, heldY, 0)
            activity.dispatchTouchEvent(down)
            down.recycle()
        }
        idle(14)
        val heldCapture = capture(activity, root, "nav-held.png")
        val heldTabNow = EvoGeometry.require("evo-nav-0")
        runOnUiThread {
            // Cancel instead of releasing: the tab must not be selected by this probe.
            val cancel = MotionEvent.obtain(heldTime, heldTime + 16L, MotionEvent.ACTION_CANCEL, heldX, heldY, 0)
            activity.dispatchTouchEvent(cancel)
            cancel.recycle()
        }
        idle(8)
        val restingTabLuma = meanLuminance(restingCapture, heldTab)
        val heldTabLuma = meanLuminance(heldCapture, heldTabNow)
        check(heldTabLuma - restingTabLuma < 6f) {
            "pressing a tab painted a selection surface behind the lens: " +
                "rest=$restingTabLuma held=$heldTabLuma"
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
        drawOnce(root)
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
            "expanded lens must escape the bar vertically: lens=$liveLens nav=$nav " + navState()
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

    /**
     * The core regression: the lens must sit under the finger on every pointer move, must not
     * commit a tab until release, must survive rapid reversal and an interrupted settle, and
     * must ask for a high refresh rate only while it is actually moving.
     */
    @Test
    fun lensTracksFingerAndCommitsOnlyOnRelease() {
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val visual = UiSettings(theme = UiTheme.EVOREZ_DARK, fontScale = 1f)
        val selections = mutableListOf<Int>()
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
                    Box(Modifier.fillMaxSize().background(Color(0xFF0B0B0D))) {
                        MeeTubeBackdropHost(
                            floating = {
                                MeeTubeBottomNavigation(
                                    destinations = destinations,
                                    selected = selected,
                                    onSelect = {
                                        selections += it
                                        selected = it
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            },
                        ) { Box(Modifier.fillMaxSize()) }
                    }
                }
            }
            val activity = checkNotNull(activity)
            fun idle(steps: Int) {
                repeat(steps) {
                    mainClock.advanceTimeBy(16)
                    waitForIdle()
                }
            }
            var time = SystemClock.uptimeMillis()
            fun dispatch(action: Int, x: Float, y: Float) {
                runOnUiThread {
                    val event = MotionEvent.obtain(time, time, action, x, y, 0)
                    activity.dispatchTouchEvent(event)
                    event.recycle()
                }
            }
            fun lensCentre(): Float {
                drawOnce(activity.findViewById<View>(android.R.id.content))
                val lens = checkNotNull(EvoGeometry.bounds("evo-nav-lens")) { "lens has no bounds" }
                return (lens.left + lens.right) / 2f
            }
            fun tabCentre(index: Int): Float {
                val tab = EvoGeometry.require("evo-nav-$index")
                return (tab.left + tab.right) / 2f
            }

            idle(10)
            val y = (EvoGeometry.require("evo-nav-0").let { (it.top + it.bottom) / 2f })

            // Press: a subtle swell in place, before any movement.
            dispatch(MotionEvent.ACTION_DOWN, tabCentre(0), y)
            idle(3)
            check(EvoGeometry.flag("evo-nav-state", "lensSwell")) {
                "press must swell the lens slightly"
            }
            check(selections.isEmpty()) { "a press must not navigate: $selections" }

            // Drag across all four tabs in small steps: the lens must be under the finger each
            // time, not snapping between tab centres.
            val startX = tabCentre(0)
            val endX = tabCentre(3)
            val steps = 12
            for (step in 1..steps) {
                time += 16L
                val x = startX + (endX - startX) * step / steps
                dispatch(MotionEvent.ACTION_MOVE, x, y)
                idle(1)
                val centre = lensCentre()
                check(kotlin.math.abs(centre - x) <= 2.5f) {
                    "lens did not follow the finger at step $step: lens=$centre finger=$x " + navState()
                }
            }
            check(selections.isEmpty()) {
                "crossing tabs must not commit navigation: $selections"
            }
            check(EvoGeometry.flag("evo-nav-state", "highRefresh")) {
                "a high refresh rate must be requested while the lens is moving"
            }
            check(EvoGeometry.flag("evo-nav-state", "lensGrown")) {
                "the lens must grow while dragging"
            }

            // Release commits exactly once, on the tab under the finger.
            time += 16L
            dispatch(MotionEvent.ACTION_UP, endX, y)
            idle(30)
            check(selections == listOf(3)) { "release must commit tab 3 once: $selections" }
            check(kotlin.math.abs(lensCentre() - tabCentre(3)) <= 2f) {
                "lens must rest on the committed tab: ${lensCentre()} vs ${tabCentre(3)}"
            }
            check(!EvoGeometry.flag("evo-nav-state", "highRefresh")) {
                "the refresh-rate hint must be released once the lens is idle"
            }
            check(!EvoGeometry.flag("evo-nav-state", "lensGrown")) {
                "lens must shrink back to a capsule after release"
            }

            // Rapid reversal: drag right past tab 2, then back to tab 1 and release.
            dispatch(MotionEvent.ACTION_DOWN, tabCentre(3), y)
            idle(2)
            time += 16L
            dispatch(MotionEvent.ACTION_MOVE, tabCentre(3) - 12f, y)
            idle(1)
            time += 16L
            dispatch(MotionEvent.ACTION_MOVE, tabCentre(2), y)
            idle(1)
            time += 16L
            val reversedX = tabCentre(1) + 8f
            dispatch(MotionEvent.ACTION_MOVE, reversedX, y)
            idle(1)
            check(kotlin.math.abs(lensCentre() - reversedX) <= 2.5f) {
                "lens must follow a reversal immediately: ${lensCentre()} vs $reversedX"
            }
            time += 16L
            dispatch(MotionEvent.ACTION_UP, reversedX, y)
            idle(30)
            check(selections == listOf(3, 1)) { "reversal must commit the nearest tab: $selections" }

            // A plain tap glides the lens without growing it.
            dispatch(MotionEvent.ACTION_DOWN, tabCentre(0), y)
            idle(2)
            time += 16L
            dispatch(MotionEvent.ACTION_UP, tabCentre(0), y)
            idle(30)
            check(selections == listOf(3, 1, 0)) { "a tap must commit its tab: $selections" }
            check(kotlin.math.abs(lensCentre() - tabCentre(0)) <= 2f) {
                "lens must glide to the tapped tab: ${lensCentre()} vs ${tabCentre(0)}"
            }

            // Interrupted settle: release, then grab the lens again while it is still gliding.
            dispatch(MotionEvent.ACTION_DOWN, tabCentre(1), y)
            idle(2)
            time += 16L
            dispatch(MotionEvent.ACTION_MOVE, tabCentre(1) + 25f, y)
            idle(1)
            time += 16L
            dispatch(MotionEvent.ACTION_UP, tabCentre(1) + 25f, y)
            idle(2) // the settle towards tab 1 is still in flight
            dispatch(MotionEvent.ACTION_DOWN, tabCentre(1) + 25f, y)
            idle(1)
            time += 16L
            val interruptedX = tabCentre(2) + 6f
            dispatch(MotionEvent.ACTION_MOVE, interruptedX, y)
            idle(1)
            check(kotlin.math.abs(lensCentre() - interruptedX) <= 2.5f) {
                "a new drag must cancel the settling spring at once: ${lensCentre()} vs $interruptedX"
            }
            time += 16L
            dispatch(MotionEvent.ACTION_UP, interruptedX, y)
            idle(30)
            check(selections.last() == 2) { "interrupted settle must commit tab 2: $selections" }
        }
    }

    private fun meanLuminance(bitmap: Bitmap, bounds: EvoNodeBounds): Float {
        var total = 0L
        var count = 0L
        val left = bounds.left.toInt().coerceIn(0, bitmap.width - 1)
        val right = bounds.right.toInt().coerceIn(0, bitmap.width - 1)
        val top = bounds.top.toInt().coerceIn(0, bitmap.height - 1)
        val bottom = bounds.bottom.toInt().coerceIn(0, bitmap.height - 1)
        for (y in top..bottom) {
            for (x in left..right) {
                val pixel = bitmap.getPixel(x, y)
                total += (android.graphics.Color.red(pixel) + android.graphics.Color.green(pixel) +
                    android.graphics.Color.blue(pixel)) / 3
                count++
            }
        }
        return if (count == 0L) 0f else total.toFloat() / count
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

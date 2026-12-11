@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.executing.app

import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.node.RootForTest
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.ui.components.EvoGeometry
import com.executing.app.ui.components.EvoNodeBounds
import com.executing.app.ui.screens.ExecutingRoot
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.ExecutingTheme
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * L8: Robolectric layout geometry at 360dp, font scales 1.0/1.3 and both themes.
 * These are node/window measurements, not screenshot inspection.
 */
@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EvoLayoutGeometryTest {
    private var currentRoot: View? = null

    private val density: Float
        get() = RuntimeEnvironment.getApplication().resources.displayMetrics.density

    @Before
    fun resetGeometry() {
        EvoGeometry.reset()
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            app.container.database.clearAllTables()
        }
    }

    private fun tokenGeometryAndNavigationLabelsAreNotTruncated() {
        val (activity, root) = launch(0, UiTheme.EVOREZ_DARK, 1.3f)
        try {
            val top = EvoGeometry.require("evo-top-bar")
            val logo = EvoGeometry.require("evo-logo")
            val action = EvoGeometry.require("evo-header-action")
            assertDp(56f, top.height, "top bar height")
            assertDp(38f, logo.width, "logo width")
            assertDp(40f, action.width, "top action width")
            for (index in 0 until 4) {
                val item = EvoGeometry.require("evo-nav-$index")
                assertTrue("nav item $index starts inside 360dp", item.left >= -0.5f)
                assertTrue("nav item $index ends inside 360dp", item.right <= root.width + 0.5f)
                assertTrue("nav item $index is at least 48dp tall", item.height >= 48f * density - 0.5f)
                assertFalse(
                    "nav label $index must not ellipsize at 1.3x",
                    EvoGeometry.flag("evo-nav-$index", "truncated"),
                )
            }
        } finally {
            activity.pause().stop().destroy()
        }
    }

    private fun darkChromeAndPermanentDock() {
        val (activity, root) = launch(0, UiTheme.EVOREZ_DARK, 1f)
        try {
            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(android.graphics.Canvas(bitmap))
            val top = EvoGeometry.require("evo-top-bar")
            val nav = EvoGeometry.require("evo-bottom-nav")
            val topPixel = bitmap.getPixel(
                (top.left + 4f * density).roundToInt().coerceIn(0, bitmap.width - 1),
                (top.top + top.height / 2f).roundToInt().coerceIn(0, bitmap.height - 1),
            )
            assertColorClose(EvoTokens.Background.toArgb(), topPixel, "top bar")
            // The dock is a Settings-style segmented control: inset from both screen edges
            // inside a full-width opaque surface, and pinned to the bottom edge.
            assertTrue(
                "the dock must be inset like the settings segmented control",
                nav.left > 0.5f && nav.right < root.width - 0.5f,
            )
            val inset = 16f * density
            assertTrue(
                "the dock inset must be the shared 16dp page margin: " + nav.left,
                abs(nav.left - inset) <= 1f && abs((root.width - nav.right) - inset) <= 1f,
            )
            assertTrue(
                "the dock must sit at the bottom edge, above the gesture area",
                nav.bottom <= root.height + 0.5f,
            )
            val indicator = EvoGeometry.require("evo-nav-indicator")
            assertTrue(
                "selected tab pill must stay inside the dock",
                indicator.left >= nav.left && indicator.right <= nav.right &&
                    indicator.top >= nav.top && indicator.bottom <= nav.bottom,
            )
            // The selected tab is the accent pill, sampled at the first tab's centre where only
            // the pill is drawn (the icon and label sit below that point).
            val x = (nav.left + nav.width / 8f).roundToInt().coerceIn(0, bitmap.width - 1)
            // 8dp down from the dock top is inside the pill and above the centred icon.
            val y = (nav.top + 8f * density).roundToInt().coerceIn(0, bitmap.height - 1)
            val pixel = bitmap.getPixel(x, y)
            val accent = androidx.compose.ui.graphics.Color(
                com.executing.app.core.AccentPresets.DEFAULT,
            ).toArgb()
            val grid = buildString {
                append("dock colours (x every 24px, y every 12px):")
                for (gy in nav.top.toInt()..nav.bottom.toInt() step 12) {
                    append('\n')
                    for (gx in nav.left.toInt()..nav.right.toInt() step 24) {
                        val c = bitmap.getPixel(
                            gx.coerceIn(0, bitmap.width - 1),
                            gy.coerceIn(0, bitmap.height - 1),
                        )
                        append(String.format("%08X ", c))
                    }
                }
            }
            assertTrue(
                "selected tab must be painted in the accent colour, got " +
                    Integer.toHexString(pixel) + grid,
                abs(android.graphics.Color.red(pixel) - android.graphics.Color.red(accent)) <= 6 &&
                    abs(android.graphics.Color.green(pixel) - android.graphics.Color.green(accent)) <= 6 &&
                    abs(android.graphics.Color.blue(pixel) - android.graphics.Color.blue(accent)) <= 6,
            )
        } finally {
            activity.pause().stop().destroy()
        }
    }

    private fun homeLayoutContractHoldsInDarkAndLightAtBothFontScales() {
        forEachThemeAndScale { theme, scale ->
            assertScreenLayout(
                "Home",
                tab = 0,
                contentNode = "home-greeting",
                endNode = "home-end",
                theme = theme,
                scale = scale,
            )
        }
    }

    private fun zeroHabitStartHereCardRetiresAfterDisciplineTemplate() {
        val (activity, root) = launch(0, UiTheme.EVOREZ_DARK, 1f, seed = false)
        try {
            awaitGeometry("home-start-here")
            EvoGeometry.require("home-start-here")
            EvoGeometry.require("home-start-add-habit")
            val template = EvoGeometry.require("home-start-template")
            tap(activity.get(), root, (template.left + template.right) / 2f, (template.top + template.bottom) / 2f)
            EvoGeometry.reset()
            idle()
            awaitGeometry("home-greeting")
            idle(12)
            assertTrue(
                "Start Here must retire after the Discipline Template is chosen",
                EvoGeometry.bounds("home-start-here") == null,
            )
        } finally {
            activity.pause().stop().destroy()
        }
    }

    private fun habitsLayoutContractHoldsInDarkAndLightAtBothFontScales() {
        forEachThemeAndScale { theme, scale ->
            assertScreenLayout(
                "Habits",
                tab = 1,
                contentNode = "habits-top",
                endNode = "habits-end",
                theme = theme,
                scale = scale,
            )
        }
    }

    private fun plannerLayoutContractHoldsInDarkAndLightAtBothFontScales() {
        forEachThemeAndScale { theme, scale ->
            assertScreenLayout(
                "Planner",
                tab = 2,
                contentNode = "planner-top",
                endNode = "planner-end",
                theme = theme,
                scale = scale,
            )
        }
    }

    private fun statsLayoutContractHoldsInDarkAndLightAtBothFontScales() {
        forEachThemeAndScale { theme, scale ->
            assertScreenLayout(
                "Stats",
                tab = 3,
                contentNode = "stats-top",
                endNode = "stats-end",
                theme = theme,
                scale = scale,
            )
        }
    }

    @Test
    fun evoLayoutAndChromeContractsHold() {
        tokenGeometryAndNavigationLabelsAreNotTruncated()
        darkChromeAndPermanentDock()
        homeLayoutContractHoldsInDarkAndLightAtBothFontScales()
        habitsLayoutContractHoldsInDarkAndLightAtBothFontScales()
        plannerLayoutContractHoldsInDarkAndLightAtBothFontScales()
        statsLayoutContractHoldsInDarkAndLightAtBothFontScales()
        calendarAndCustomizeLayoutsHoldAtBothFontScales()
        settingsAndTabBackReturnHomeWithPermanentDock()
        zeroHabitStartHereCardRetiresAfterDisciplineTemplate()
    }

    /** Back is Home-first, and the dock keeps its geometry on every destination. */
    private fun settingsAndTabBackReturnHomeWithPermanentDock() {
        val (activity, root) = launch(0, UiTheme.EVOREZ_DARK, 1f)
        try {
            awaitGeometry("evo-header-action")
            val preservedChrome = setOf(
                "evo-bottom-nav",
                "evo-nav-indicator",
                "evo-nav-0",
                "evo-nav-1",
                "evo-nav-2",
                "evo-nav-3",
            )
            val homeNav = EvoGeometry.require("evo-bottom-nav")
            val settings = EvoGeometry.require("evo-header-action")
            EvoGeometry.reset(preserveIds = preservedChrome)
            tap(
                activity.get(),
                root,
                (settings.left + settings.right) / 2f,
                (settings.top + settings.bottom) / 2f,
            )
            awaitGeometry("evo-settings-back")
            assertStableDock(homeNav, "Settings")

            activity.get().runOnUiThread {
                activity.get().onBackPressedDispatcher.onBackPressed()
            }
            EvoGeometry.reset(preserveIds = preservedChrome)
            idle(12)
            awaitGeometry("home-greeting")
            assertStableDock(homeNav, "Settings Back")

            listOf(1 to "habits-top", 3 to "stats-top").forEach { (tab, marker) ->
                val destination = EvoGeometry.require("evo-nav-$tab")
                val x = (destination.left + destination.right) / 2f
                val y = (destination.top + destination.bottom) / 2f
                EvoGeometry.reset(preserveIds = preservedChrome)
                tap(activity.get(), root, x, y)
                awaitGeometry(marker)
                activity.get().runOnUiThread {
                    activity.get().onBackPressedDispatcher.onBackPressed()
                }
                EvoGeometry.reset(preserveIds = preservedChrome)
                idle(12)
                awaitGeometry("home-greeting")
                assertStableDock(homeNav, "tab $tab Back")
            }
        } finally {
            activity.pause().stop().destroy()
        }
    }

    private fun assertStableDock(
        expected: EvoNodeBounds,
        label: String,
    ) {
        val actual = EvoGeometry.require("evo-bottom-nav")
        assertTrue(
            "$label must keep the same dock geometry",
            abs(actual.left - expected.left) <= 1f &&
                abs(actual.top - expected.top) <= 1f &&
                abs(actual.right - expected.right) <= 1f &&
                abs(actual.bottom - expected.bottom) <= 1f,
        )
        assertTrue(
            "$label dock must keep its inset page margin",
            actual.left > 0.5f && actual.right < (currentRoot?.width ?: actual.right.toInt()) - 0.5f,
        )
    }

    private fun calendarAndCustomizeLayoutsHoldAtBothFontScales() {
        forEachThemeAndScale { theme, scale ->
            listOf(true to false, false to true).forEach { (calendar, customize) ->
                val (activity, root) = launch(
                    0,
                    theme,
                    scale,
                    calendarOpen = calendar,
                    customizeOpen = customize,
                )
                try {
                    awaitGeometry("evo-top-bar")
                    val top = EvoGeometry.require("evo-top-bar")
                    val body = EvoGeometry.require("evo-content")
                    assertDp(56f, top.height, if (calendar) "Calendar top bar" else "Customize top bar")
                    assertTrue("reserved body must have area", body.width > 0f && body.height > 0f)
                    assertTrue(
                        "reserved content must start below the top bar",
                        body.top >= top.bottom - 0.75f,
                    )
                    assertTrue(
                        "top bar must stay inside 360dp",
                        top.left >= -0.5f && top.right <= root.width + 0.5f,
                    )
                } finally {
                    activity.pause().stop().destroy()
                }
            }
        }
    }

    private fun forEachThemeAndScale(block: (String, Float) -> Unit) {
        listOf(UiTheme.EVOREZ_DARK, UiTheme.LIGHT).forEach { theme ->
            listOf(1f, 1.3f).forEach { scale -> block(theme, scale) }
        }
    }

    private fun assertScreenLayout(
        label: String,
        tab: Int,
        contentNode: String,
        endNode: String,
        theme: String,
        scale: Float,
    ) {
        val (activity, root) = launch(tab, theme, scale)
        try {
            awaitGeometry(contentNode)
            val body = EvoGeometry.require("evo-content")
            assertTrue("body geometry should have area: $body", body.width > 0f && body.height > 0f)
            val top = EvoGeometry.require("evo-top-bar")
            val nav = EvoGeometry.require("evo-bottom-nav")
            val content = EvoGeometry.require(contentNode)
            assertDp(56f, top.height, "$label top bar")
            when (label) {
                "Home" -> {
                    awaitGeometry("home-hero")
                    assertDp(EvoTokens.HeroHeight.value, EvoGeometry.require("home-hero").height, "home hero height")
                    assertTrue(
                        "Seeded Home must not show the zero-habit Start Here card",
                        EvoGeometry.bounds("home-start-here") == null,
                    )
                }
                "Habits" -> {
                    awaitGeometry("habit-cell-first")
                    val cell = EvoGeometry.require("habit-cell-first")
                    assertDp(48f, cell.width, "habit cell width")
                    assertDp(EvoTokens.HabitRowHeight.value, cell.height, "habit row height")
                    EvoGeometry.require("habits-sticky-labels")
                    EvoGeometry.require("habits-sticky-sigma")
                }
                "Stats" -> {
                    awaitGeometry("stats-period")
                    assertDp(
                        EvoTokens.SegmentedHeight.value,
                        EvoGeometry.require("stats-period").height,
                        "stats period height",
                    )
                    awaitGeometry("stats-score-4")
                    val tiles = (0..4).map { EvoGeometry.require("stats-score-$it") }
                    for (index in 1..4) {
                        assertTrue(
                            "scorecard tile $index must share the 3+2 grid width",
                            abs(tiles[index].width - tiles[0].width) <= 1f,
                        )
                    }
                    assertTrue(
                        "first scorecard row must contain three equal tiles",
                        abs(tiles[0].top - tiles[1].top) <= 1f &&
                            abs(tiles[0].top - tiles[2].top) <= 1f,
                    )
                    assertTrue(
                        "second scorecard row must contain two equal tiles",
                        abs(tiles[3].top - tiles[4].top) <= 1f &&
                            tiles[3].top >= tiles[0].bottom - 1f,
                    )
                    EvoGeometry.require("stats-trend")
                }
            }
            assertTrue(
                "$label content must start below the reserved top bar",
                content.top >= top.bottom - 0.75f,
            )
            assertTrue(
                "$label top bar must remain inside the 360dp window",
                top.left >= -0.5f && top.right <= root.width + 0.5f,
            )
            assertTrue(
                "$label nav must remain inside the window",
                nav.left >= -0.5f && nav.right <= root.width + 0.5f && nav.bottom <= root.height + 0.5f,
            )
            scrollToEnd(activity.get(), root, endNode)
            awaitGeometry(endNode)
            // Scrolling towards the end of a page hides the dock by design; one downward swipe
            // brings it back, and only then is the end-of-content clearance measured.
            revealDock(activity.get(), root)
            idle(24)
            val dock = EvoGeometry.require("evo-bottom-nav")
            val end = EvoGeometry.require(endNode)
            val clearance = dock.top - end.bottom
            assertTrue(
                "$label end content must stop at least 16dp above the dock " +
                    "(clearance=${clearance / density}dp, end=$end, nav=$nav)",
                clearance >= 16f * density - 1.5f,
            )
        } finally {
            activity.pause().stop().destroy()
        }
    }

    private fun launch(
        tab: Int,
        theme: String,
        scale: Float,
        seed: Boolean = true,
        calendarOpen: Boolean = false,
        customizeOpen: Boolean = false,
    ): Pair<org.robolectric.android.controller.ActivityController<ComponentActivity>, View> {
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        val (container, stored) = if (seed) {
            EvorezSmokeHarness.seed()
        } else {
            kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                app.container.database.clearAllTables()
            }
            val stored = kotlinx.coroutines.runBlocking {
                app.container.settings.setOnboardingDone(true)
                app.container.uiSettings.restore(UiSettings(theme = theme, fontScale = scale))
                app.container.settings.current()
            }
            app.container to stored
        }
        if (seed) {
            val seededHabits = kotlinx.coroutines.runBlocking {
                container.database.dao().observeHabits().first()
            }
            assertTrue("seed must persist before composition", seededHabits.isNotEmpty())
        }
        val visual = UiSettings(theme = theme, fontScale = scale)
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        EvoGeometry.reset()
        controller.get().setContent {
            ExecutingTheme(uiSettings = visual) {
                ExecutingRoot(
                    container = container,
                    settings = stored,
                    onExport = {},
                    onImport = {},
                    onRequestNotificationPermission = {},
                    uiSettings = visual,
                            initialTab = tab,
                    initialCalendarOpen = calendarOpen,
                    initialCustomizeOpen = customizeOpen,
                )
            }
        }
        val root = controller.get().findViewById<View>(android.R.id.content)
        currentRoot = root
        idle(12)
        return controller to root
    }

    private fun tap(activity: ComponentActivity, root: View, x: Float, y: Float) {
        val time = android.os.SystemClock.uptimeMillis()
        activity.runOnUiThread {
            val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, y, 0)
            root.dispatchTouchEvent(down)
            down.recycle()
        }
        idle(2)
        activity.runOnUiThread {
            val up = MotionEvent.obtain(time, time + 16L, MotionEvent.ACTION_UP, x, y, 0)
            root.dispatchTouchEvent(up)
            up.recycle()
        }
        idle(12)
    }

    /** A downward swipe: the page scrolls back towards its start and the dock returns. */
    private fun revealDock(activity: ComponentActivity, root: View) {
        var time = android.os.SystemClock.uptimeMillis()
        val x = root.width * 0.55f
        activity.runOnUiThread {
            val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, root.height * 0.3f, 0)
            root.dispatchTouchEvent(down)
            down.recycle()
        }
        idle(3)
        repeat(8) { step ->
            time += 16L
            val y = root.height * (0.3f + 0.3f * (step + 1) / 8f)
            activity.runOnUiThread {
                val move = MotionEvent.obtain(time, time, MotionEvent.ACTION_MOVE, x, y, 0)
                root.dispatchTouchEvent(move)
                move.recycle()
            }
            idle(3)
        }
        time += 16L
        activity.runOnUiThread {
            val up = MotionEvent.obtain(time, time, MotionEvent.ACTION_UP, x, root.height * 0.6f, 0)
            root.dispatchTouchEvent(up)
            up.recycle()
        }
    }

    private fun scrollToEnd(activity: ComponentActivity, root: View, endNode: String) {
        repeat(16) {
            if (EvoGeometry.bounds(endNode) != null) return
            val x = root.width * 0.55f
            val startY = root.height * 0.78f
            val endY = root.height * 0.22f
            var time = android.os.SystemClock.uptimeMillis()
            activity.runOnUiThread {
                val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, startY, 0)
                root.dispatchTouchEvent(down)
                down.recycle()
            }
            idle(3)
            repeat(12) { step ->
                time += 16L
                val y = startY + (endY - startY) * (step + 1) / 12f
                activity.runOnUiThread {
                    val move = MotionEvent.obtain(time, time, MotionEvent.ACTION_MOVE, x, y, 0)
                    root.dispatchTouchEvent(move)
                    move.recycle()
                }
                idle(3)
            }
            time += 16L
            activity.runOnUiThread {
                val up = MotionEvent.obtain(time, time, MotionEvent.ACTION_UP, x, endY, 0)
                root.dispatchTouchEvent(up)
                up.recycle()
            }
            idle(8)
        }
    }

    private fun awaitGeometry(id: String, attempts: Int = 120) {
        repeat(attempts) {
            if (EvoGeometry.bounds(id) != null) return
            idle(2)
        }
    }

    private fun idle(steps: Int = 6) {
        repeat(steps) {
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            shadowOf(android.os.Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS)
            currentRoot?.let { root ->
                findRootForTest(root)?.measureAndLayoutForTest()
            }
            Thread.sleep(2)
        }
    }

    private fun findRootForTest(view: View): RootForTest? {
        if (view is RootForTest) return view
        if (view is android.view.ViewGroup) {
            for (index in 0 until view.childCount) {
                findRootForTest(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun assertDp(expected: Float, actualPx: Float, label: String) {
        val actual = actualPx / density
        assertTrue("$label: expected ${expected}dp, was ${actual}dp", abs(actual - expected) <= 1.0f)
    }

    private fun assertColorClose(expected: Int, actual: Int, label: String) {
        fun close(a: Int, b: Int) = abs(a - b) <= 12
        assertTrue(
            "$label colour ${Integer.toHexString(actual)} should be ${Integer.toHexString(expected)}",
            close(android.graphics.Color.red(expected), android.graphics.Color.red(actual)) &&
                close(android.graphics.Color.green(expected), android.graphics.Color.green(actual)) &&
                close(android.graphics.Color.blue(expected), android.graphics.Color.blue(actual)),
        )
    }
}

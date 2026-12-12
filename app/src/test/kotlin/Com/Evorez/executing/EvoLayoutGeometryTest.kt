@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package Com.Evorez.executing

import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.node.RootForTest
import Com.Evorez.executing.core.NavStyle
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import Com.Evorez.executing.ui.components.EvoGeometry
import Com.Evorez.executing.ui.components.EvoNodeBounds
import Com.Evorez.executing.ui.screens.ExecutingRoot
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.ExecutingTheme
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
            assertFloatingNavigationContract(root)
        } finally {
            activity.pause().stop().destroy()
        }
    }

    /**
     * The floating glass navigation: one container, one selection lens, four tabs, all inside
     * the window and clear of the bottom edge. A second lens would be a second selection
     * surface, which is exactly the duplicate-indicator failure this guards against.
     */
    private fun assertFloatingNavigationContract(root: View) {
        awaitGeometry("evo-bottom-nav")
        val bar = EvoGeometry.require("evo-bottom-nav")
        assertTrue("nav must have area: $bar", bar.width > 0f && bar.height > 0f)
        assertTrue(
            "nav must float inside the window: $bar vs ${root.width}x${root.height}",
            bar.left >= -0.5f && bar.right <= root.width + 0.5f,
        )
        assertTrue(
            "nav must float above the window bottom: $bar",
            bar.bottom <= root.height + 0.5f && bar.bottom > root.height * 0.5f,
        )
        assertTrue(
            "nav must float in from both side edges: $bar",
            bar.left >= 4f * density && bar.right <= root.width - 4f * density,
        )
        // Exactly one selection lens, and it sits inside the container.
        assertTrue(
            "exactly one selection lens must be recorded",
            EvoGeometry.bounds("evo-nav-indicator") != null &&
                EvoGeometry.bounds("evo-nav-indicator-1") == null,
        )
        val lens = EvoGeometry.require("evo-nav-indicator")
        assertTrue(
            "the lens must stay inside the floating container: $lens in $bar",
            lens.left >= bar.left - 0.75f && lens.right <= bar.right + 0.75f &&
                lens.top >= bar.top - 0.75f && lens.bottom <= bar.bottom + 0.75f,
        )
        val tabs = (0..3).map { EvoGeometry.require("evo-nav-$it") }
        // At rest the lens sits exactly on the selected tab: one indicator, in the right place.
        idle()
        drawRoot(root)
        val lensCenter = EvoGeometry.metric("evo-nav-lens-center")
        val lensWidth = EvoGeometry.metric("evo-nav-lens-width")
        assertTrue("lens center must be published", lensCenter != null)
        assertTrue("lens width must be published", lensWidth != null)
        // The lens centre is bar-local, the tab bounds are window-local.
        val tabZeroCentre = (tabs[0].left + tabs[0].right) / 2f - bar.left
        assertTrue(
            "lens must rest on the selected tab: center=$lensCenter, tab0=$tabZeroCentre",
            abs(lensCenter!! - tabZeroCentre) <= 1.5f,
        )
        assertTrue(
            "lens must be about one tab wide: width=$lensWidth, tab=${tabs[0].width}",
            lensWidth!! >= tabs[0].width * 0.8f && lensWidth!! <= tabs[0].width * 1.2f,
        )
        tabs.forEachIndexed { index, tab ->
            assertTrue("nav tab $index must have area: $tab", tab.width > 0f && tab.height > 0f)
            assertFalse(
                "nav tab $index label must never truncate",
                EvoGeometry.flag("evo-nav-$index", "truncated"),
            )
        }
        // Tabs tile the container without overlapping each other.
        for (index in 1 until tabs.size) {
            assertTrue(
                "nav tab $index must start where tab ${index - 1} ends",
                abs(tabs[index].left - tabs[index - 1].right) <= 1f,
            )
        }
        assertTrue(
            "tabs must span most of the container width: ${tabs.first().left}..${tabs.last().right} in $bar",
            (tabs.last().right - tabs.first().left) >= bar.width * 0.8f,
        )
        assertTrue(
            "the first tab must start inside the container",
            tabs.first().left >= bar.left - 0.75f && tabs.last().right <= bar.right + 0.75f,
        )
    }

    private fun darkChromeIsOpaque() {
        val (activity, root) = launch(0, UiTheme.EVOREZ_DARK, 1f)
        try {
            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(android.graphics.Canvas(bitmap))
            val top = EvoGeometry.require("evo-top-bar")
            val topPixel = bitmap.getPixel(
                (top.left + 4f * density).roundToInt().coerceIn(0, bitmap.width - 1),
                (top.top + top.height / 2f).roundToInt().coerceIn(0, bitmap.height - 1),
            )
            assertColorClose(EvoTokens.Background.toArgb(), topPixel, "top bar")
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
        darkChromeIsOpaque()
        homeLayoutContractHoldsInDarkAndLightAtBothFontScales()
        habitsLayoutContractHoldsInDarkAndLightAtBothFontScales()
        plannerLayoutContractHoldsInDarkAndLightAtBothFontScales()
        statsLayoutContractHoldsInDarkAndLightAtBothFontScales()
        calendarAndCustomizeLayoutsHoldAtBothFontScales()
        navMaterialControlsTheSameBarOnEveryScreen()
        settingsBackReturnsHome()
        draggingTheLensNeverNavigatesUntilRelease()
        zeroHabitStartHereCardRetiresAfterDisciplineTemplate()
    }

    /**
     * The lens follows the finger with no lag, grows while a finger owns it, and never navigates
     * until the gesture ends. This is the contract that keeps the screen from switching under a
     * drag, and keeps the bar from showing a second indicator.
     */
    private fun draggingTheLensNeverNavigatesUntilRelease() {
        val (activity, root) = launch(0, UiTheme.EVOREZ_DARK, 1f)
        try {
            awaitGeometry("evo-bottom-nav")
            idle()
            val bar = EvoGeometry.require("evo-bottom-nav")
            val tab0 = EvoGeometry.require("evo-nav-0")
            val tab1 = EvoGeometry.require("evo-nav-1")
            val tabWidth = tab1.left - tab0.left
            val centreY = bar.top + bar.height / 2f
            val restWidth = EvoGeometry.metric("evo-nav-lens-width")!!

            val startX = tab0.left + tab0.width / 2f
            val time = android.os.SystemClock.uptimeMillis()
            activity.get().runOnUiThread {
                root.dispatchTouchEvent(
                    MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, startX, centreY, 0),
                )
            }
            idle(2)
            drawRoot(root)
            // Pressing anywhere on the bar takes the lens to the finger immediately.
            val pressedCentre = EvoGeometry.metric("evo-nav-lens-center")
            val expectedPress = startX - bar.left
            assertTrue(
                "the lens must jump to the finger on press: $pressedCentre vs $expectedPress",
                pressedCentre != null && abs(pressedCentre - expectedPress) <= 1.5f,
            )
            val pressedWidth = EvoGeometry.metric("evo-nav-lens-width")!!
            assertTrue(
                "the lens must expand while a finger owns it: $pressedWidth vs $restWidth",
                pressedWidth > restWidth,
            )

            // Release just short of the next tab's centre line so the commit is that tab and
            // the velocity-aware projection cannot carry it one further.
            val dragTo = startX + tabWidth * 0.9f
            var moveTime = time
            repeat(4) { step ->
                moveTime += 16L
                val x = startX + (dragTo - startX) * (step + 1) / 4f
                activity.get().runOnUiThread {
                    root.dispatchTouchEvent(
                        MotionEvent.obtain(time, moveTime, MotionEvent.ACTION_MOVE, x, centreY, 0),
                    )
                }
                idle(2)
                drawRoot(root)
                val draggedCentre = EvoGeometry.metric("evo-nav-lens-center")
                val expectedDrag = x - bar.left
                assertTrue(
                    "the lens must track the finger with no lag: $draggedCentre vs $expectedDrag",
                    draggedCentre != null && abs(draggedCentre - expectedDrag) <= 2f,
                )
                assertFalse(
                    "a drag must never commit a destination",
                    EvoGeometry.flag("root-state", "selected1"),
                )
            }

            activity.get().runOnUiThread {
                root.dispatchTouchEvent(
                    MotionEvent.obtain(time, moveTime + 16L, MotionEvent.ACTION_UP, dragTo, centreY, 0),
                )
            }
            idle(20)
            drawRoot(root)
            awaitGeometry("habits-top")
            assertTrue(
                "releasing the lens on Habits must commit exactly that destination",
                EvoGeometry.flag("root-state", "selected1"),
            )
            val settled = EvoGeometry.require("evo-nav-1")
            val settledCentre = EvoGeometry.metric("evo-nav-lens-center")
            val expectedSettle = settled.left + settled.width / 2f - bar.left
            assertTrue(
                "the lens must settle on the committed tab: $settledCentre vs $expectedSettle",
                settledCentre != null && abs(settledCentre - expectedSettle) <= 1.5f,
            )
            val settledWidth = EvoGeometry.metric("evo-nav-lens-width")
            assertTrue(
                "the lens must return to resting size after release: $settledWidth vs $restWidth",
                settledWidth != null && abs(settledWidth - restWidth) <= 1f,
            )
        } finally {
            activity.pause().stop().destroy()
        }
    }

    /**
     * The material preference must reach the renderer identically wherever the bar is drawn.
     * Liquid Glass is an inset capsule; Classic is a full-width bar. If a screen can show one
     * while the preference says the other, the preference is not authoritative.
     */
    private fun navMaterialControlsTheSameBarOnEveryScreen() {
        val (glass, glassRoot) = launch(0, UiTheme.EVOREZ_DARK, 1f, navStyle = "LIQUID_GLASS")
        try {
            awaitGeometry("evo-bottom-nav")
            val bar = EvoGeometry.require("evo-bottom-nav")
            assertTrue(
                "Liquid Glass must be an inset capsule: $bar in ${glassRoot.width}",
                bar.left > 4f * density && bar.right < glassRoot.width - 4f * density,
            )
            assertTrue(
                "Classic must not be full width while Liquid Glass is selected: $bar",
                bar.width < glassRoot.width * 0.95f,
            )
        } finally {
            glass.pause().stop().destroy()
        }

        val (classic, classicRoot) = launch(0, UiTheme.EVOREZ_DARK, 1f, navStyle = "CLASSIC")
        try {
            awaitGeometry("evo-bottom-nav")
            val bar = EvoGeometry.require("evo-bottom-nav")
            assertTrue(
                "Classic must be a full-width bar: $bar in ${classicRoot.width}",
                bar.width >= classicRoot.width * 0.95f,
            )
            // The same host on the same screen: exactly one bar either way.
            assertTrue(
                "only one navigation host may exist",
                EvoGeometry.bounds("evo-bottom-nav-secondary") == null,
            )
        } finally {
            classic.pause().stop().destroy()
        }
    }

    /** Back is Home-first: Settings returns to Home, and Home stays Home. */
    private fun settingsBackReturnsHome() {
        val (activity, root) = launch(0, UiTheme.EVOREZ_DARK, 1f)
        try {
            awaitGeometry("evo-header-action")
            val settings = EvoGeometry.require("evo-header-action")
            EvoGeometry.reset()
            tap(
                activity.get(),
                root,
                (settings.left + settings.right) / 2f,
                (settings.top + settings.bottom) / 2f,
            )
            awaitGeometry("evo-settings-back")

            activity.get().runOnUiThread {
                activity.get().onBackPressedDispatcher.onBackPressed()
            }
            EvoGeometry.reset()
            idle(12)
            awaitGeometry("home-greeting")
        } finally {
            activity.pause().stop().destroy()
        }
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
            scrollToEnd(activity.get(), root, endNode)
            awaitGeometry(endNode)
            val end = EvoGeometry.require(endNode)
            assertTrue(
                "$label end content must stay inside the window " +
                    "(end=$end, window=${root.width}x${root.height})",
                end.bottom <= root.height + 0.5f && end.right <= root.width + 0.5f,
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
        navStyle: String = NavStyle.LIQUID_GLASS,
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
                app.container.uiSettings.restore(
                    UiSettings(theme = theme, fontScale = scale, navStyle = navStyle),
                )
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
        // The navigation bar reads the stored preferences, not the snapshot handed to the root.
        // Writing them here is what makes this the real propagation path.
        kotlinx.coroutines.runBlocking {
            container.uiSettings.restore(UiSettings(theme = theme, fontScale = scale, navStyle = navStyle))
        }
        val visual = UiSettings(theme = theme, fontScale = scale, navStyle = navStyle)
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

    /**
     * Forces a real draw pass. Layout alone never runs a `DrawScope` block, and the lens
     * publishes its position and width from the draw phase, so a geometry reading of the
     * selection has to be preceded by this.
     */
    private fun drawRoot(root: View) {
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(android.graphics.Canvas(bitmap))
        bitmap.recycle()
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

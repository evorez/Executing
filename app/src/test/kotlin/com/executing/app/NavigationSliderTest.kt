package com.executing.app

import com.executing.app.ui.screens.navigationPositionForX
import com.executing.app.ui.screens.navigationTargetForPosition
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationSliderTest {
    @Test
    fun touchPositionMapsToTabCentresAndClampsAtEdges() {
        val tabWidth = 100f
        assertEquals(0f, navigationPositionForX(50f, tabWidth, 4), 0.001f)
        assertEquals(1f, navigationPositionForX(150f, tabWidth, 4), 0.001f)
        assertEquals(3f, navigationPositionForX(350f, tabWidth, 4), 0.001f)
        assertEquals(0f, navigationPositionForX(-40f, tabWidth, 4), 0.001f)
        assertEquals(3f, navigationPositionForX(900f, tabWidth, 4), 0.001f)
    }

    @Test
    fun dragReleaseSnapsToNearestDestination() {
        assertEquals(0, navigationTargetForPosition(-2f, 4))
        assertEquals(1, navigationTargetForPosition(1.49f, 4))
        assertEquals(2, navigationTargetForPosition(1.50f, 4))
        assertEquals(3, navigationTargetForPosition(9f, 4))
        assertEquals(0, navigationTargetForPosition(2f, 0))
    }
}

package Com.Evorez.executing

import Com.Evorez.executing.core.DiagnosticEvent
import Com.Evorez.executing.core.LocalDiagnostics
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = ExecutingApplication::class)
class LocalDiagnosticsTest {
    @Before
    fun resetLog() {
        LocalDiagnostics.install(RuntimeEnvironment.getApplication())
        LocalDiagnostics.clear()
    }

    @After
    fun leaveCleanLog() {
        LocalDiagnostics.clear()
    }

    @Test
    fun keepsOnlyTheNewestFiftyEventsAndBuildsCopyText() {
        repeat(55) { index -> LocalDiagnostics.caught("event $index") }
        val snapshot = LocalDiagnostics.snapshot()
        assertEquals(50, snapshot.events.size)
        assertEquals(50, snapshot.caughtCount)
        assertEquals("event 5", snapshot.events.first().message)
        assertEquals("event 54", snapshot.events.last().message)
        assertTrue(snapshot.logText.contains("event 54"))
        assertFalse(snapshot.logText.contains("event 4\n"))
        assertEquals("No fatal crashes recorded.", snapshot.crashText)
    }

    @Test
    fun clearRemovesEveryStoredEvent() {
        LocalDiagnostics.caught("temporary", IllegalStateException("expected"))
        assertTrue(LocalDiagnostics.snapshot().events.isNotEmpty())
        LocalDiagnostics.clear()
        val snapshot = LocalDiagnostics.snapshot()
        assertTrue(snapshot.events.isEmpty())
        assertEquals(0, snapshot.caughtCount)
        assertEquals(DiagnosticEvent.KIND_CAUGHT, "CAUGHT")
    }
}

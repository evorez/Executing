package `in`.evorez.executing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.focus.FocusMediaSession
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * P5.3 / P8.3 · lockscreen, headset and Bluetooth controls.
 *
 * A `MediaSession` is the only way Android shows controls on the lockscreen. Two things must hold:
 * the buttons dispatch the *same* service actions the notification uses (so the two can never drift),
 * and attaching or releasing must never be able to break a running Focus session on a device that
 * does not support media buttons.
 */
@RunWith(RobolectricTestRunner::class)
class P5FocusLockscreenControlsTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        FocusMediaSession.release()
    }

    @After
    fun tearDown() {
        FocusMediaSession.release()
    }

    @Test
    fun `locking the screen offers pause and end, using the notification's own actions`() {
        val pause = FocusForegroundService.buildActionIntent(context, FocusForegroundService.ACTION_PAUSE)
        val end = FocusForegroundService.buildActionIntent(context, FocusForegroundService.ACTION_END)

        assertThat(pause.action).isEqualTo(FocusForegroundService.ACTION_PAUSE)
        assertThat(end.action).isEqualTo(FocusForegroundService.ACTION_END)
        // Same component, so a lockscreen tap re-enters the running service rather than a new one.
        assertThat(pause.component?.className).isEqualTo(FocusForegroundService::class.java.name)
        assertThat(end.component?.className).isEqualTo(FocusForegroundService::class.java.name)
    }

    @Test
    fun `attach and release are safe on any device`() {
        FocusMediaSession.attach(
            context = context,
            label = "Deep Work",
            remainingMillis = 25 * 60_000L,
            isPaused = false,
            onPause = {},
            onEnd = {}
        )
        // No exception, whatever the platform supports.
        FocusMediaSession.release()
        assertThat(FocusMediaSession.isAttached).isFalse()
    }

    @Test
    fun `an unknown remaining time never invents progress`() {
        assertThat(FocusMediaSession.positionFor(null)).isEqualTo(0L)
        assertThat(FocusMediaSession.positionFor(-5_000L)).isEqualTo(0L)
        assertThat(FocusMediaSession.positionFor(90_000L)).isEqualTo(90_000L)
    }

    @Test
    fun `releasing twice is harmless`() {
        FocusMediaSession.release()
        FocusMediaSession.release()
        assertThat(FocusMediaSession.isAttached).isFalse()
    }
}

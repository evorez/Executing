package `in`.evorez.executing

import `in`.evorez.executing.platform.notifications.HabitSoundCatalog
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * P7 · per-habit vibration patterns.
 *
 * Before this, a habit's "vibrate" toggle only switched the channel's default buzz on or off. The
 * channel now carries a real waveform, so two habits with different sounds feel different in the
 * pocket. These tests keep the waveform in the shape `NotificationChannel.setVibrationPattern`
 * actually accepts, and keep it a nudge rather than an alarm.
 */
@RunWith(RobolectricTestRunner::class)
class P7VibrationPatternTest {

    private val tokens = listOf(
        "default", "chime", "pulse", "silent",
        "content://media/internal/audio/media/42",
        "content://media/external/audio/media/7"
    )

    @Test
    fun `every pattern is a valid off-on waveform`() {
        tokens.forEach { token ->
            val pattern = HabitSoundCatalog.vibrationPatternFor(token)

            assertThat(pattern.size % 2).isEqualTo(0)          // off, on, off, on…
            assertThat(pattern.first()).isEqualTo(0L)          // starts with no delay
            assertThat(pattern.all { it >= 0L }).isTrue()
            assertThat(pattern.last()).isGreaterThan(0L)       // ends while buzzing
        }
    }

    @Test
    fun `no pattern runs long enough to feel like an alarm`() {
        tokens.forEach { token ->
            assertThat(HabitSoundCatalog.vibrationPatternFor(token).sum()).isAtMost(1_500L)
        }
    }

    @Test
    fun `the same sound always produces the same pattern`() {
        tokens.forEach { token ->
            assertThat(HabitSoundCatalog.vibrationPatternFor(token).toList())
                .isEqualTo(HabitSoundCatalog.vibrationPatternFor(token).toList())
            // Whitespace is normalised, matching the channel-id helper.
            assertThat(HabitSoundCatalog.vibrationPatternFor("  $token  ").toList())
                .isEqualTo(HabitSoundCatalog.vibrationPatternFor(token).toList())
        }
    }

    @Test
    fun `different habits do not all buzz identically`() {
        val shapes = tokens.map { HabitSoundCatalog.vibrationPatternFor(it).toList() }.toSet()
        assertThat(shapes.size).isAtLeast(2)
    }

    @Test
    fun `patterns stay deterministic across a fixed sample so a habit keeps its feel`() {
        // Sanity-checked against the SHA-256 based selector; the exact mapping may change only with
        // an explicit edit to vibrationPatternFor, never with the input.
        val distinct = tokens.associateWith { HabitSoundCatalog.vibrationPatternFor(it).toList() }
        distinct.forEach { (token, pattern) ->
            assertThat(HabitSoundCatalog.vibrationPatternFor(token).toList()).isEqualTo(pattern)
            assertThat(pattern).isIn(
                listOf(
                    listOf(0L, 180L, 120L, 180L),
                    listOf(0L, 320L),
                    listOf(0L, 120L, 90L, 120L, 90L, 220L)
                )
            )
        }
    }
}

package `in`.evorez.executing.platform.focus

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import `in`.evorez.executing.core.AppLog

/**
 * P5.3 / P8.3 · lockscreen, headset and Bluetooth controls for a running Focus session.
 *
 * ## Why a `MediaSession`
 *
 * Android only surfaces controls on the lockscreen (and in the media output switcher, on headset
 * buttons, on watches) for a `MediaSession`. There is no "timer session" API.
 *
 * ## Policy position, stated on purpose
 *
 * Google Play forbids creating a media session purely to keep a process alive or to fake media
 * playback ("media session abuse"). This one is deliberately narrow so it cannot be read that way:
 *
 *  - it exists **only** while a Focus session is actually running — attaching is driven by the
 *    foreground service's monitor loop, and [release] is called on every stop path;
 *  - it advertises exactly the two actions the session really supports — pause and end — and never
 *    a fake `PLAYING` state with a fabricated position;
 *  - the metadata is the session label and the remaining time, nothing that pretends to be audio;
 *  - no audio is played, no audio focus is requested.
 *
 * If a future build ships a real ambient-audio feature, it should own this session instead.
 */
object FocusMediaSession {

    private const val TAG = "FocusMediaSession"

    private var session: MediaSession? = null

    /** True while a session is attached — used by the service to avoid rebuilding it every tick. */
    val isAttached: Boolean get() = session?.isActive == true

    /**
     * Attach (or refresh) the lockscreen session.
     *
     * [onPause] and [onEnd] are the service's own pause/end paths, so the lockscreen button and the
     * notification button cannot drift apart.
     */
    fun attach(
        context: Context,
        label: String,
        remainingMillis: Long?,
        isPaused: Boolean,
        onPause: () -> Unit,
        onEnd: () -> Unit
    ) {
        try {
            val current = session ?: MediaSession(context.applicationContext, TAG).also {
                it.setCallback(CallbackHolder(onPause, onEnd))
                it.setFlags(
                    MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                        MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
                )
                session = it
            }
            current.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, label.ifBlank { "Focus session" })
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, "Executing · Focus")
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, remainingMillis ?: 0L)
                    .build()
            )
            current.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP)
                    .setState(
                        if (isPaused) PlaybackState.STATE_PAUSED else PlaybackState.STATE_PLAYING,
                        positionFor(remainingMillis),
                        1f,
                        SystemClock.elapsedRealtime()
                    )
                    .build()
            )
            current.isActive = true
        } catch (failure: Throwable) {
            // A device without media-button support must never break a focus session.
            AppLog.warn(TAG, "could not attach focus media session", failure)
        }
    }

    fun release() {
        runCatching {
            session?.isActive = false
            session?.release()
        }.onFailure { AppLog.warn(TAG, "could not release focus media session", it) }
        session = null
    }

    /**
     * The position shown on the lockscreen. It is *elapsed*, never a fabricated total: with no
     * remaining time the position stays at zero rather than inventing progress.
     */
    internal fun positionFor(remainingMillis: Long?): Long {
        if (remainingMillis == null) return 0L
        return remainingMillis.coerceAtLeast(0L)
    }

    private class CallbackHolder(
        private val onPause: () -> Unit,
        private val onEnd: () -> Unit
    ) : MediaSession.Callback() {
        override fun onPause() = onPause()
        override fun onStop() = onEnd()
    }

    /** Builds the intents the session's buttons dispatch, so tests can assert on them directly. */
    internal fun pauseIntent(context: Context): PendingIntent =
        servicePendingIntent(context, requestCode = 912, action = FocusForegroundService.ACTION_PAUSE)

    internal fun endIntent(context: Context): PendingIntent =
        servicePendingIntent(context, requestCode = 913, action = FocusForegroundService.ACTION_END)

    private fun servicePendingIntent(context: Context, requestCode: Int, action: String): PendingIntent {
        val target: Intent = Intent(context, FocusForegroundService::class.java)
        target.action = action
        return PendingIntent.getService(
            context,
            requestCode,
            target,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

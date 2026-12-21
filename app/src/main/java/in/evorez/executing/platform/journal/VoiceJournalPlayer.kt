package `in`.evorez.executing.platform.journal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import androidx.core.content.ContextCompat
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import java.io.File

data class VoicePlaybackUiState(
    val activeKey: String? = null, // "att:<id>" or "preview"
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val errorNotice: String? = null
)

/**
 * Offline seekable M4A/AAC player with speed controls (1.0x, 1.25x, 1.5x, 2.0x)
 * and automatic cleanup of decrypted temporary playback files.
 */
class VoiceJournalPlayer(private val context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var tempPlaybackFile: File? = null
    private var tempFileIsDisposable: Boolean = false
    private var noisyReceiverRegistered: Boolean = false

    private val noisyAudioReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                pause()
            }
        }
    }

    var state: VoicePlaybackUiState = VoicePlaybackUiState()
        private set

    var onStateChanged: ((VoicePlaybackUiState) -> Unit)? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            pause()
        }
    }

    fun toggleAttachment(attachment: VoiceJournalAttachmentEntity) {
        val key = "att:${attachment.id}"
        if (state.activeKey == key) {
            if (state.isPlaying) pause() else resume()
            return
        }
        val prepared = VoiceJournalStorage.preparePlaybackFile(appContext, attachment)
        if (prepared == null) {
            emitState(state.copy(errorNotice = "Audio file missing or unreadable."))
            return
        }
        startFilePlayback(key = key, file = prepared.first, isTemp = prepared.second, fallbackDurationMs = attachment.durationMs)
    }

    fun togglePreviewFile(file: File, fallbackDurationMs: Long) {
        val key = "preview"
        if (state.activeKey == key) {
            if (state.isPlaying) pause() else resume()
            return
        }
        startFilePlayback(key = key, file = file, isTemp = false, fallbackDurationMs = fallbackDurationMs)
    }

    private fun startFilePlayback(key: String, file: File, isTemp: Boolean, fallbackDurationMs: Long) {
        stop()
        if (!file.exists() || file.length() <= 0L) {
            VoiceJournalStorage.releasePlaybackFile(file, isTemp)
            emitState(VoicePlaybackUiState(errorNotice = "Recording file is unavailable."))
            return
        }
        requestAudioFocus()
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            val dur = mp.duration.toLong().takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1L)
            applySpeedToPlayer(mp, state.speed)
            mp.setOnCompletionListener {
                emitState(state.copy(isPlaying = false, positionMs = dur))
            }
            mp.start()
            mediaPlayer = mp
            tempPlaybackFile = file
            tempFileIsDisposable = isTemp
            registerNoisyReceiver()
            emitState(
                VoicePlaybackUiState(
                    activeKey = key,
                    isPlaying = true,
                    positionMs = 0L,
                    durationMs = dur,
                    speed = state.speed,
                    errorNotice = null
                )
            )
        } catch (_: Throwable) {
            runCatching { mp.release() }
            VoiceJournalStorage.releasePlaybackFile(file, isTemp)
            abandonAudioFocus()
            emitState(VoicePlaybackUiState(speed = state.speed, errorNotice = "Unable to play this audio file."))
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        if (runCatching { mp.isPlaying }.getOrDefault(false)) {
            runCatching { mp.pause() }
            unregisterNoisyReceiver()
            emitState(state.copy(isPlaying = false, positionMs = mp.currentPosition.toLong()))
        }
    }

    fun resume() {
        val mp = mediaPlayer ?: return
        requestAudioFocus()
        runCatching {
            applySpeedToPlayer(mp, state.speed)
            mp.start()
            registerNoisyReceiver()
            emitState(state.copy(isPlaying = true, errorNotice = null))
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(1L)).toInt()
        runCatching { mp.seekTo(clamped) }
        emitState(state.copy(positionMs = clamped.toLong()))
    }

    fun cycleSpeed(): Float {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - state.speed) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        mediaPlayer?.let { applySpeedToPlayer(it, next) }
        emitState(state.copy(speed = next))
        return next
    }

    fun pollProgress() {
        val mp = mediaPlayer ?: return
        if (!state.isPlaying) return
        val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(state.positionMs)
        val playing = runCatching { mp.isPlaying }.getOrDefault(false)
        emitState(state.copy(positionMs = pos, isPlaying = playing))
    }

    fun stop() {
        unregisterNoisyReceiver()
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        VoiceJournalStorage.releasePlaybackFile(tempPlaybackFile, tempFileIsDisposable)
        tempPlaybackFile = null
        tempFileIsDisposable = false
        abandonAudioFocus()
        emitState(VoicePlaybackUiState(speed = state.speed))
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                noisyAudioReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { appContext.unregisterReceiver(noisyAudioReceiver) }
        noisyReceiverRegistered = false
    }

    private fun applySpeedToPlayer(mp: MediaPlayer, speed: Float) {
        runCatching {
            val wasPlaying = mp.isPlaying
            mp.playbackParams = PlaybackParams().setSpeed(speed)
            if (!wasPlaying && mp.isPlaying) mp.pause()
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener(focusListener)
            .build()
        focusRequest = req
        am.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        focusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    private fun emitState(next: VoicePlaybackUiState) {
        state = next
        onStateChanged?.invoke(next)
    }
}

package `in`.evorez.executing.platform.journal

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

object VoiceRecordingSessionTracker {
    private val _isRecordingActive = MutableStateFlow(false)
    val isRecordingActive: StateFlow<Boolean> = _isRecordingActive.asStateFlow()

    internal fun update(phase: VoiceRecorderPhase) {
        _isRecordingActive.value = (phase == VoiceRecorderPhase.RECORDING || phase == VoiceRecorderPhase.PAUSED)
    }
}

enum class VoiceRecorderPhase {
    IDLE,
    RECORDING,
    PAUSED,
    PREVIEW
}

data class VoiceRecorderUiState(
    val phase: VoiceRecorderPhase = VoiceRecorderPhase.IDLE,
    val elapsedMs: Long = 0L,
    val waveform: List<Float> = emptyList(),
    val tempFile: File? = null,
    val statusNotice: String? = null
)

/**
 * Native offline AAC/M4A voice recorder for Journal entries.
 * Handles pause/resume, live amplitude sampling, audio focus interruptions, and safe lifecycle teardown.
 */
class VoiceJournalRecorder(private val context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var recorder: MediaRecorder? = null
    private var focusRequest: AudioFocusRequest? = null
    private var tempFile: File? = null
    private var accumulatedMs: Long = 0L
    private var activeSegmentStartRealtimeMs: Long = 0L
    private val waveformSamples = ArrayDeque<Float>(40)

    var state: VoiceRecorderUiState = VoiceRecorderUiState()
        private set

    var onStateChanged: ((VoiceRecorderUiState) -> Unit)? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK
        ) {
            if (state.phase == VoiceRecorderPhase.RECORDING) {
                pause("Recording paused due to audio interruption.")
            }
        }
    }

    fun startRecording(): Boolean {
        if (state.phase == VoiceRecorderPhase.RECORDING || state.phase == VoiceRecorderPhase.PAUSED) {
            return false
        }
        discard()
        val outputFile = VoiceJournalStorage.createTempRecordingFile(appContext)
        if (!requestAudioFocus()) {
            emitState(
                VoiceRecorderUiState(
                    phase = VoiceRecorderPhase.IDLE,
                    statusNotice = "Microphone is currently in use by another app."
                )
            )
            return false
        }

        val mr = createMediaRecorder()
        return try {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(64000)
            mr.setAudioChannels(1)
            mr.setMaxFileSize(VoiceJournalStorage.MAX_SINGLE_RECORDING_BYTES)
            mr.setOutputFile(outputFile.absolutePath)
            mr.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED) {
                    stopForPreview("Max recording size reached — ready to preview.")
                }
            }
            mr.prepare()
            mr.start()

            recorder = mr
            tempFile = outputFile
            accumulatedMs = 0L
            activeSegmentStartRealtimeMs = SystemClock.elapsedRealtime()
            waveformSamples.clear()
            emitState(
                VoiceRecorderUiState(
                    phase = VoiceRecorderPhase.RECORDING,
                    elapsedMs = 0L,
                    waveform = emptyList(),
                    tempFile = outputFile,
                    statusNotice = null
                )
            )
            true
        } catch (_: Throwable) {
            runCatching { mr.release() }
            runCatching { outputFile.delete() }
            abandonAudioFocus()
            emitState(
                VoiceRecorderUiState(
                    phase = VoiceRecorderPhase.IDLE,
                    statusNotice = "Unable to access microphone right now."
                )
            )
            false
        }
    }

    fun pause(notice: String? = null) {
        val mr = recorder ?: return
        if (state.phase != VoiceRecorderPhase.RECORDING) return
        val now = SystemClock.elapsedRealtime()
        accumulatedMs += (now - activeSegmentStartRealtimeMs).coerceAtLeast(0L)
        runCatching { mr.pause() }
        emitState(
            state.copy(
                phase = VoiceRecorderPhase.PAUSED,
                elapsedMs = accumulatedMs,
                statusNotice = notice
            )
        )
    }

    fun resume(): Boolean {
        val mr = recorder ?: return false
        if (state.phase != VoiceRecorderPhase.PAUSED) return false
        if (!requestAudioFocus()) {
            emitState(state.copy(statusNotice = "Audio focus unavailable to resume."))
            return false
        }
        return try {
            mr.resume()
            activeSegmentStartRealtimeMs = SystemClock.elapsedRealtime()
            emitState(
                state.copy(
                    phase = VoiceRecorderPhase.RECORDING,
                    statusNotice = null
                )
            )
            true
        } catch (_: Throwable) {
            emitState(state.copy(statusNotice = "Unable to resume recording."))
            false
        }
    }

    fun pollMeter() {
        val mr = recorder ?: return
        if (state.phase != VoiceRecorderPhase.RECORDING) return
        val amp = runCatching { (mr.maxAmplitude / 32767f).coerceIn(0.05f, 1f) }.getOrDefault(0.08f)
        if (waveformSamples.size >= 36) waveformSamples.removeFirst()
        waveformSamples.addLast(amp)
        val total = accumulatedMs + (SystemClock.elapsedRealtime() - activeSegmentStartRealtimeMs).coerceAtLeast(0L)
        emitState(
            state.copy(
                elapsedMs = total,
                waveform = waveformSamples.toList()
            )
        )
    }

    fun stopForPreview(notice: String? = null): File? {
        val mr = recorder ?: return tempFile?.takeIf { it.exists() && it.length() > 0L }
        val finalDuration = if (state.phase == VoiceRecorderPhase.RECORDING) {
            accumulatedMs + (SystemClock.elapsedRealtime() - activeSegmentStartRealtimeMs).coerceAtLeast(0L)
        } else {
            accumulatedMs
        }
        val finalizedOk = runCatching {
            mr.stop()
            true
        }.getOrDefault(false)
        runCatching { mr.release() }
        recorder = null
        abandonAudioFocus()

        val file = tempFile
        if (!finalizedOk || file == null || !file.exists() || file.length() <= 0L) {
            runCatching { file?.delete() }
            tempFile = null
            emitState(VoiceRecorderUiState(phase = VoiceRecorderPhase.IDLE, statusNotice = notice ?: "Recording was too short."))
            return null
        }
        accumulatedMs = finalDuration.coerceAtLeast(400L)
        emitState(
            VoiceRecorderUiState(
                phase = VoiceRecorderPhase.PREVIEW,
                elapsedMs = accumulatedMs,
                waveform = waveformSamples.toList(),
                tempFile = file,
                statusNotice = notice
            )
        )
        return file
    }

    fun restorePreview(file: File, elapsedMs: Long) {
        if (!file.exists() || file.length() <= 0L) return
        tempFile = file
        accumulatedMs = elapsedMs.coerceAtLeast(400L)
        emitState(
            VoiceRecorderUiState(
                phase = VoiceRecorderPhase.PREVIEW,
                elapsedMs = accumulatedMs,
                waveform = waveformSamples.toList(),
                tempFile = file,
                statusNotice = null
            )
        )
    }

    fun discard() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        abandonAudioFocus()
        runCatching { tempFile?.delete() }
        tempFile = null
        accumulatedMs = 0L
        waveformSamples.clear()
        emitState(VoiceRecorderUiState(phase = VoiceRecorderPhase.IDLE))
    }

    fun release() {
        if (state.phase == VoiceRecorderPhase.RECORDING || state.phase == VoiceRecorderPhase.PAUSED) {
            stopForPreview()
        } else {
            runCatching { recorder?.release() }
            recorder = null
            abandonAudioFocus()
        }
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(appContext)
        } else {
            MediaRecorder()
        }
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return true
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener(focusListener)
            .build()
        focusRequest = req
        return am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        focusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    private fun emitState(next: VoiceRecorderUiState) {
        state = next
        VoiceRecordingSessionTracker.update(next.phase)
        onStateChanged?.invoke(next)
    }
}

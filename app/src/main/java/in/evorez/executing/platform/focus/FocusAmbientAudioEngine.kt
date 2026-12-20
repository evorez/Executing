package `in`.evorez.executing.platform.focus

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import `in`.evorez.executing.domain.model.FocusAmbientSound
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural ambient sound engine backed by Android's AudioTrack in static loop mode.
 * Generates seamless 4-second PCM loops on a single background executor without external audio assets
 * or network permissions.
 */
object FocusAmbientAudioEngine {
    private const val SAMPLE_RATE = 22050
    private const val LOOP_SECONDS = 4
    private const val SAMPLE_COUNT = SAMPLE_RATE * LOOP_SECONDS

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var currentSound: FocusAmbientSound = FocusAmbientSound.NONE

    @Volatile
    private var currentVolume: Float = 0.45f

    @Volatile
    private var audioFocusRequest: AudioFocusRequest? = null

    fun syncPlayback(
        context: Context,
        sound: FocusAmbientSound,
        volume: Float,
        shouldPlay: Boolean
    ) {
        val safeVol = volume.coerceIn(0f, 1f)
        currentVolume = safeVol
        if (!shouldPlay || sound == FocusAmbientSound.NONE || safeVol <= 0.01f) {
            stop(context)
            return
        }
        val appCtx = context.applicationContext
        executor.execute {
            runCatching {
                val existing = audioTrack
                if (existing != null && currentSound == sound && existing.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    existing.setVolume(safeVol)
                    return@execute
                }
                releaseTrackInternal()
                val pcm = generateSeamlessLoop(sound)
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(pcm.size * 2)
                val byteSize = (pcm.size * 2).coerceAtLeast(minBuf)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteSize)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, pcm.size, -1)
                track.setVolume(safeVol)
                requestAudioFocus(appCtx)
                track.play()
                audioTrack = track
                currentSound = sound
            }
        }
    }

    fun updateVolume(volume: Float) {
        val safeVol = volume.coerceIn(0f, 1f)
        currentVolume = safeVol
        runCatching { audioTrack?.setVolume(safeVol) }
    }

    fun stop(context: Context? = null) {
        executor.execute {
            releaseTrackInternal()
            currentSound = FocusAmbientSound.NONE
            context?.let { abandonAudioFocus(it.applicationContext) }
        }
    }

    private fun releaseTrackInternal() {
        runCatching {
            audioTrack?.let { t ->
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    t.pause()
                }
                t.flush()
                t.release()
            }
        }
        audioTrack = null
    }

    private fun requestAudioFocus(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener { change ->
                    when (change) {
                        AudioManager.AUDIOFOCUS_LOSS -> stop(context)
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> runCatching { audioTrack?.setVolume(currentVolume * 0.25f) }
                        AudioManager.AUDIOFOCUS_GAIN -> runCatching { audioTrack?.setVolume(currentVolume) }
                    }
                }
                .build()
            audioFocusRequest = req
            am.requestAudioFocus(req)
        }
    }

    private fun abandonAudioFocus(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        }
    }

    internal fun generateSeamlessLoop(sound: FocusAmbientSound): ShortArray {
        val raw = FloatArray(SAMPLE_COUNT)
        val rng = Random(sound.ordinal * 7919 + 42)
        var brown = 0f
        var lp = 0f
        var lp2 = 0f

        for (i in 0 until SAMPLE_COUNT) {
            val t = i.toDouble() / SAMPLE_RATE
            val white = rng.nextFloat() * 2f - 1f
            val sample = when (sound) {
                FocusAmbientSound.NONE -> 0f
                FocusAmbientSound.WHITE_NOISE -> {
                    lp = lp * 0.65f + white * 0.35f
                    lp * 0.24f
                }
                FocusAmbientSound.BROWN_NOISE -> {
                    brown = (brown + white * 0.045f).coerceIn(-1f, 1f) * 0.992f
                    brown * 0.58f
                }
                FocusAmbientSound.RAIN -> {
                    lp = lp * 0.72f + white * 0.28f
                    val droplet = if (rng.nextFloat() < 0.0028f) (rng.nextFloat() * 0.45f) else 0f
                    lp2 = lp2 * 0.88f + droplet * 0.12f
                    val swell = (0.85 + 0.15 * sin(2.0 * PI * 0.25 * t)).toFloat()
                    (lp * 0.28f + lp2 * 0.45f) * swell
                }
                FocusAmbientSound.LOFI_PULSE -> {
                    val f1 = sin(2.0 * PI * 130.81 * t).toFloat() // C3
                    val f2 = sin(2.0 * PI * 164.81 * t).toFloat() // E3
                    val f3 = sin(2.0 * PI * 196.00 * t).toFloat() // G3
                    val f4 = sin(2.0 * PI * 246.94 * t).toFloat() // B3
                    val env = (0.55 + 0.45 * sin(2.0 * PI * 0.5 * t)).toFloat()
                    lp = lp * 0.85f + white * 0.15f
                    ((f1 * 0.25f + f2 * 0.18f + f3 * 0.16f + f4 * 0.12f) * env * 0.35f) + lp * 0.05f
                }
                FocusAmbientSound.FOREST_WIND -> {
                    brown = (brown + white * 0.03f).coerceIn(-1f, 1f) * 0.99f
                    val gust = (0.55 + 0.45 * sin(2.0 * PI * 0.25 * t + 0.8)).toFloat()
                    lp = lp * 0.90f + brown * 0.10f
                    lp * 0.65f * gust
                }
                FocusAmbientSound.SOFT_FIRE -> {
                    brown = (brown + white * 0.04f).coerceIn(-1f, 1f) * 0.985f
                    val crackle = if (rng.nextFloat() < 0.0018f) (rng.nextFloat() * 0.75f - 0.2f) else 0f
                    lp = lp * 0.78f + crackle * 0.22f
                    brown * 0.42f + lp * 0.36f
                }
                FocusAmbientSound.LIBRARY_AIR -> {
                    brown = (brown + white * 0.025f).coerceIn(-1f, 1f) * 0.994f
                    lp = lp * 0.92f + white * 0.08f
                    (brown * 0.30f + lp * 0.10f)
                }
            }
            raw[i] = sample
        }

        // Crossfade 250ms boundary so loop point is click-free
        val fadeSamples = (SAMPLE_RATE * 0.25).toInt().coerceAtMost(SAMPLE_COUNT / 4)
        for (i in 0 until fadeSamples) {
            val alpha = (0.5 * (1.0 - cos(PI * i / fadeSamples))).toFloat()
            val tailIdx = SAMPLE_COUNT - fadeSamples + i
            val blended = raw[i] * alpha + raw[tailIdx] * (1f - alpha)
            raw[i] = blended
            raw[tailIdx] = blended
        }

        return ShortArray(SAMPLE_COUNT) { idx ->
            (raw[idx].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }
}

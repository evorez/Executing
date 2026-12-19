package `in`.evorez.executing.platform.haptics

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import `in`.evorez.executing.R
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Low-latency app-wide UI & completion sound effects engine backed by SoundPool.
 * Generates crisp, subtle, warm PCM cues into app cache once on a background executor
 * and also loads R.raw.executing_chime so every click, tab switch, completion, and
 * 100% celebration plays reliably across all themes without UI-thread jank.
 */
object ExecutingSoundEngine {

    private const val SAMPLE_RATE = 22050
    private val initStarted = AtomicBoolean(false)
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var tapSoundId: Int = 0

    @Volatile
    private var switchSoundId: Int = 0

    @Volatile
    private var completeSoundId: Int = 0

    @Volatile
    private var uncheckSoundId: Int = 0

    @Volatile
    private var celebrationSoundId: Int = 0

    @Volatile
    private var chimeSoundId: Int = 0

    private var lastTapMs = 0L
    private var lastCompleteMs = 0L

    fun ensureInitialized(context: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        val appCtx = context.applicationContext
        executor.execute {
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build()
                soundPool = pool

                val cacheDir = File(appCtx.cacheDir, "executing_sfx").apply { mkdirs() }
                val tapFile = File(cacheDir, "sfx_tap_v1.wav")
                val switchFile = File(cacheDir, "sfx_switch_v1.wav")
                val completeFile = File(cacheDir, "sfx_complete_v1.wav")
                val uncheckFile = File(cacheDir, "sfx_uncheck_v1.wav")
                val celebrationFile = File(cacheDir, "sfx_celebration_v1.wav")

                if (!tapFile.exists()) writePcmWav(tapFile, buildTapPcm())
                if (!switchFile.exists()) writePcmWav(switchFile, buildSwitchPcm())
                if (!completeFile.exists()) writePcmWav(completeFile, buildCompletePcm())
                if (!uncheckFile.exists()) writePcmWav(uncheckFile, buildUncheckPcm())
                if (!celebrationFile.exists()) writePcmWav(celebrationFile, buildCelebrationPcm())

                tapSoundId = pool.load(tapFile.absolutePath, 1)
                switchSoundId = pool.load(switchFile.absolutePath, 1)
                completeSoundId = pool.load(completeFile.absolutePath, 1)
                uncheckSoundId = pool.load(uncheckFile.absolutePath, 1)
                celebrationSoundId = pool.load(celebrationFile.absolutePath, 1)
                chimeSoundId = pool.load(appCtx, R.raw.executing_chime, 1)
            }
        }
    }

    fun playTap(context: Context?, enabled: Boolean) {
        if (!enabled || context == null) return
        ensureInitialized(context)
        val now = SystemClock.elapsedRealtime()
        if (now - lastTapMs < 48L) return
        lastTapMs = now
        playSample(tapSoundId, 0.34f, 1.0f)
    }

    fun playSwitch(context: Context?, enabled: Boolean) {
        if (!enabled || context == null) return
        ensureInitialized(context)
        val now = SystemClock.elapsedRealtime()
        if (now - lastTapMs < 48L) return
        lastTapMs = now
        playSample(switchSoundId, 0.38f, 1.0f)
    }

    fun playComplete(context: Context?, enabled: Boolean) {
        if (!enabled || context == null) return
        ensureInitialized(context)
        val now = SystemClock.elapsedRealtime()
        if (now - lastCompleteMs < 80L) return
        lastCompleteMs = now
        playSample(completeSoundId, 0.72f, 1.0f)
    }

    fun playUncheck(context: Context?, enabled: Boolean) {
        if (!enabled || context == null) return
        ensureInitialized(context)
        val now = SystemClock.elapsedRealtime()
        if (now - lastCompleteMs < 80L) return
        lastCompleteMs = now
        playSample(uncheckSoundId, 0.42f, 1.0f)
    }

    fun playCelebration(context: Context?, enabled: Boolean) {
        if (!enabled || context == null) return
        ensureInitialized(context)
        playSample(celebrationSoundId, 0.85f, 1.0f)
    }

    fun playChime(context: Context?, enabled: Boolean) {
        if (!enabled || context == null) return
        ensureInitialized(context)
        val id = if (chimeSoundId != 0) chimeSoundId else completeSoundId
        playSample(id, 0.80f, 1.0f)
    }

    private fun playSample(sampleId: Int, volume: Float, rate: Float) {
        val pool = soundPool ?: return
        if (sampleId == 0) return
        runCatching {
            pool.play(sampleId, volume, volume, 1, 0, rate)
        }
    }

    private fun buildTapPcm(): ShortArray {
        val len = (SAMPLE_RATE * 0.028f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 140f)
            val freq = 880f + 220f * exp(-t * 180f)
            val sample = sin(2.0 * PI * freq * t) * env * 0.45
            (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun buildSwitchPcm(): ShortArray {
        val len = (SAMPLE_RATE * 0.036f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 110f)
            val freq = 660f + 280f * (i.toFloat() / len)
            val sample = sin(2.0 * PI * freq * t) * env * 0.48
            (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun buildUncheckPcm(): ShortArray {
        val len = (SAMPLE_RATE * 0.065f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 55f)
            val freq = 520f - 170f * (i.toFloat() / len)
            val sample = sin(2.0 * PI * freq * t) * env * 0.46
            (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun buildCompletePcm(): ShortArray {
        val len = (SAMPLE_RATE * 0.24f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            val note1 = if (t < 0.14f) sin(2.0 * PI * 783.99 * t) * exp(-t * 24f) * 0.50 else 0.0 // G5
            val t2 = (t - 0.055f).coerceAtLeast(0f)
            val note2 = if (t >= 0.055f) sin(2.0 * PI * 1046.50 * t2) * exp(-t2 * 16f) * 0.62 else 0.0 // C6
            val sample = (note1 + note2).coerceIn(-0.95, 0.95)
            (sample * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildCelebrationPcm(): ShortArray {
        val len = (SAMPLE_RATE * 0.48f).toInt()
        val notes = listOf(
            0.00f to 523.25f, // C5
            0.07f to 659.25f, // E5
            0.14f to 783.99f, // G5
            0.21f to 1046.50f // C6
        )
        return ShortArray(len) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            var mix = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val dt = t - start
                    mix += sin(2.0 * PI * freq * dt) * exp(-dt * 10f) * 0.34
                }
            }
            (mix.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun writePcmWav(outFile: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm) body.putShort(s)
        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            fos.write(body.array())
        }
    }
}

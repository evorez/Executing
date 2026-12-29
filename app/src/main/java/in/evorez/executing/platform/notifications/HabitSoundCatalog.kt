package `in`.evorez.executing.platform.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import `in`.evorez.executing.data.db.HabitEntity
import java.security.MessageDigest

data class BundledHabitSound(
    val token: String,
    val label: String
)

/**
 * Genuine API 26–35+ per-habit notification sound & vibration channel catalog.
 *
 * On Android 8+ (API 26+), NotificationChannel sound and vibration are immutable after creation,
 * and Notification.Builder.setSound/setVibrate are ignored by the OS. Rather than simulating
 * notifications with uncontrolled MediaPlayer playback inside a BroadcastReceiver, this catalog:
 * - Maps Default + Vibrate/No-Vibrate and Silent + Vibrate/No-Vibrate to fixed OS channels.
 * - Maps distinct bundled or system sound URIs (plus vibration flag) to bounded deterministic
 *   OS channels (`executing_hs_<hash>`, capped at [MAX_DYNAMIC_CHANNELS]) so two habits with
 *   different selected sounds genuinely emit their respective OS-controlled notification sounds,
 *   respect OS DND, respect user System Channel Settings, and prune unused channels cleanly.
 */
object HabitSoundCatalog {
    const val TOKEN_DEFAULT = ""
    const val TOKEN_SILENT = "silent"
    /** Legacy alias mapped to [TOKEN_DEFAULT] so older configs continue resolving cleanly. */
    const val TOKEN_CHIME = "bundled:chime"
    const val TOKEN_BELL = "bundled:bell"
    const val TOKEN_PULSE = "bundled:pulse"
    const val MAX_DYNAMIC_CHANNELS = 8

    val BUNDLED_SOUNDS: List<BundledHabitSound> = listOf(
        BundledHabitSound(TOKEN_DEFAULT, "Default"),
        BundledHabitSound(TOKEN_SILENT, "Silent"),
        BundledHabitSound(TOKEN_BELL, "Soft Bell"),
        BundledHabitSound(TOKEN_PULSE, "Zen Pulse")
    )

    fun displayLabel(context: Context, token: String): String {
        val trimmed = token.trim()
        if (trimmed == TOKEN_DEFAULT || trimmed == TOKEN_CHIME) return "Default"
        val bundled = BUNDLED_SOUNDS.firstOrNull { it.token == trimmed }
        if (bundled != null) return bundled.label
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return "Default"
        if (!isUriReadable(context, parsed)) return "Default (restored fallback)"
        return runCatching {
            RingtoneManager.getRingtone(context, parsed)?.getTitle(context)?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: "System Sound"
    }

    /**
     * Returns a user-visible explanation when [token] + [vibrate] will fall back to the
     * Default channel (unreadable custom URI or all [MAX_DYNAMIC_CHANNELS] dynamic slots in use).
     */
    fun fallbackNoticeOrNull(
        context: Context,
        token: String,
        vibrate: Boolean
    ): String? {
        val trimmed = token.trim()
        if (trimmed == TOKEN_DEFAULT || trimmed == TOKEN_CHIME || trimmed == TOKEN_SILENT) return null
        val isBundledDynamic = trimmed == TOKEN_BELL || trimmed == TOKEN_PULSE
        if (!isBundledDynamic) {
            val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
            if (parsed == null || !isUriReadable(context, parsed)) {
                return "Selected sound is unavailable on this device — Default sound will be used."
            }
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return null
        val targetId = dynamicChannelIdFor(trimmed, vibrate)
        if (nm.getNotificationChannel(targetId) == null) {
            val dynamicCount = nm.notificationChannels.count {
                it.id.startsWith(NotificationChannels.DYNAMIC_HABIT_SOUND_PREFIX)
            }
            if (dynamicCount >= MAX_DYNAMIC_CHANNELS) {
                return "$MAX_DYNAMIC_CHANNELS custom sound channels active — using Default sound."
            }
        }
        return null
    }

    fun isUriReadable(context: Context, uri: Uri): Boolean {
        return runCatching {
            when (uri.scheme) {
                ContentResolver.SCHEME_ANDROID_RESOURCE -> true
                ContentResolver.SCHEME_CONTENT, ContentResolver.SCHEME_FILE -> {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
                }
                else -> false
            }
        }.getOrDefault(false)
    }

    fun resolvePlayableUriOrFallback(context: Context, token: String): Uri? {
        return when (token) {
            TOKEN_SILENT -> null
            TOKEN_DEFAULT, TOKEN_CHIME -> NotificationChannels.reminderSoundUri(context)
            TOKEN_BELL -> NotificationChannels.softBellSoundUri(context)
            TOKEN_PULSE -> NotificationChannels.zenPulseSoundUri(context)
            else -> {
                val parsed = runCatching { Uri.parse(token) }.getOrNull()
                if (parsed != null && isUriReadable(context, parsed)) {
                    parsed
                } else {
                    NotificationChannels.reminderSoundUri(context)
                }
            }
        }
    }

    /**
     * Pure deterministic channel ID helper for any non-default, non-silent sound + vibration pair.
     */
    fun dynamicChannelIdFor(token: String, vibrate: Boolean): String {
        val normalized = token.trim()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$normalized|$vibrate".toByteArray(Charsets.UTF_8))
        val hex = digest.take(5).joinToString("") { "%02x".format(it) }
        return "${NotificationChannels.DYNAMIC_HABIT_SOUND_PREFIX}$hex"
    }

    /**
     * Waveform used when a habit's vibration toggle is on — in the alternating
     * "off, on, off, on…" form `NotificationChannel.setVibrationPattern` expects, in milliseconds.
     *
     * Three shapes are picked deterministically from the sound token, so two habits with different
     * sounds do not buzz identically while the same habit always buzzes the same way across
     * reinstalls. Every shape stays well under a second and a half: a reminder is a nudge, not an alarm.
     */
    fun vibrationPatternFor(token: String): LongArray {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(token.trim().toByteArray(Charsets.UTF_8))
        return when ((digest.first().toInt() and 0xFF) % 3) {
            0 -> longArrayOf(0, 180, 120, 180)
            1 -> longArrayOf(0, 320)
            else -> longArrayOf(0, 120, 90, 120, 90, 220)
        }
    }

    fun defaultChannelId(vibrate: Boolean): String =
        if (vibrate) NotificationChannels.HABITS_CHANNEL_ID
        else NotificationChannels.HABITS_NO_VIBRATE_CHANNEL_ID

    fun silentChannelId(vibrate: Boolean): String =
        if (vibrate) NotificationChannels.HABITS_SILENT_VIBRATE_CHANNEL_ID
        else NotificationChannels.HABITS_SILENT_CHANNEL_ID

    /**
     * Resolves (and ensures on API 26+) the genuine OS NotificationChannel for a habit's
     * configured sound token and vibration preference, safely falling back to Default when
     * a custom URI is unreadable or the bounded dynamic channel cap is reached.
     */
    fun resolveChannelIdForHabit(
        context: Context,
        token: String,
        vibrate: Boolean
    ): String {
        val trimmed = token.trim()
        if (trimmed == TOKEN_SILENT) return silentChannelId(vibrate)
        if (trimmed == TOKEN_DEFAULT || trimmed == TOKEN_CHIME) return defaultChannelId(vibrate)

        val uri: Uri? = when (trimmed) {
            TOKEN_BELL -> NotificationChannels.softBellSoundUri(context)
            TOKEN_PULSE -> NotificationChannels.zenPulseSoundUri(context)
            else -> {
                val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
                if (parsed != null && isUriReadable(context, parsed)) parsed else null
            }
        }
        if (uri == null) return defaultChannelId(vibrate)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return defaultChannelId(vibrate)

        val channelId = dynamicChannelIdFor(trimmed, vibrate)
        val existing = nm.getNotificationChannel(channelId)
        if (existing != null) return channelId

        val dynamicCount = nm.notificationChannels.count {
            it.id.startsWith(NotificationChannels.DYNAMIC_HABIT_SOUND_PREFIX)
        }
        if (dynamicCount >= MAX_DYNAMIC_CHANNELS) {
            return defaultChannelId(vibrate)
        }

        val soundLabel = displayLabel(context, trimmed)
        val name = if (vibrate) "Task Sound: $soundLabel" else "Task Sound: $soundLabel (Quiet Vib)"
        val ch = NotificationChannel(
            channelId,
            name,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Dedicated notification channel for task reminders using $soundLabel"
            setSound(uri, NotificationChannels.notificationAudioAttributes())
            enableVibration(vibrate)
            if (vibrate) setVibrationPattern(vibrationPatternFor(trimmed))
        }
        runCatching { nm.createNotificationChannel(ch) }
        return if (nm.getNotificationChannel(channelId) != null) channelId else defaultChannelId(vibrate)
    }

    /**
     * Ensures channels exist for active reminder habits and prunes stale dynamic channels
     * no longer referenced by any active habit.
     */
    fun syncHabitChannels(context: Context, activeHabits: List<HabitEntity>) {
        NotificationChannels.ensureCreated(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val desiredDynamicIds = LinkedHashSet<String>()
        val reminderHabits = activeHabits.filter { !it.isArchived && it.reminderEnabled }
        reminderHabits.forEach { habit ->
            val resolvedId = resolveChannelIdForHabit(
                context = context,
                token = habit.reminderSoundUri,
                vibrate = habit.reminderVibrationEnabled
            )
            if (resolvedId.startsWith(NotificationChannels.DYNAMIC_HABIT_SOUND_PREFIX)) {
                desiredDynamicIds += resolvedId
            }
        }

        nm.notificationChannels
            .filter {
                it.id.startsWith(NotificationChannels.DYNAMIC_HABIT_SOUND_PREFIX) &&
                    it.id !in desiredDynamicIds
            }
            .forEach { stale ->
                runCatching { nm.deleteNotificationChannel(stale.id) }
            }
    }

    fun persistUriPermissionIfPossible(context: Context, uri: Uri) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    /** Explicit user-initiated sound preview inside the habit editor UI only. */
    fun playPreview(context: Context, token: String, vibrate: Boolean) {
        if (vibrate) {
            triggerShortVibration(context)
        }
        if (token == TOKEN_SILENT) return
        val uri = resolvePlayableUriOrFallback(context, token) ?: return
        playOneShotUri(context, uri, AudioAttributes.USAGE_NOTIFICATION)
    }

    private fun playOneShotUri(context: Context, uri: Uri, usage: Int) {
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener { runCatching { it.release() } }
                setOnErrorListener { player, _, _ ->
                    runCatching { player.release() }
                    true
                }
                prepare()
                start()
            }
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching {
                    if (mp.isPlaying) mp.stop()
                    mp.release()
                }
            }, 4000L)
        }
    }

    fun triggerShortVibration(context: Context) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vib?.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}

package `in`.evorez.executing.domain.engine

/**
 * Turns the facts the app actually stores into a sentence the backup screen is allowed to say.
 *
 * Built 2026-12-24 for the owner's item "replace misleading Synced status with accurate backup
 * status". The screen used to print "Connected" or "Auto Backup On" whenever a Google account was
 * signed in — words that read like the data is safe. An account can be signed in for months with a
 * backup timestamp of zero, and the old label said nothing about that.
 *
 * So this is deliberately dull: it only reports the last successful write and how old it is. It
 * never claims a backup exists when [#lastBackupAtMillis] is zero, it never rounds "3 weeks" up to
 * "recent", and it says nothing at all about whether the *next* backup will work — that is the
 * sync engine's job, not a label's.
 *
 * Pure function, no Android imports, so the wording rules are unit-testable.
 */
enum class BackupFreshness {
    /** No Google account on this device, so there is no cloud backup to talk about. */
    NOT_CONNECTED,

    /** Signed in, but nothing has ever been written. */
    NEVER,

    JUST_NOW,

    HOURS_AGO,

    DAYS_AGO,

    WEEKS_AGO,

    MONTHS_AGO
}

/**
 * @param freshness which sentence to print
 * @param amount the number that goes into it (hours, days, weeks or months); 0 for the kinds that
 *        carry no number, so callers never have to null-check before formatting
 */
data class BackupStatusDescriptor(
    val freshness: BackupFreshness,
    val amount: Long = 0L
) {
    val needsAmount: Boolean
        get() = freshness == BackupFreshness.HOURS_AGO ||
            freshness == BackupFreshness.DAYS_AGO ||
            freshness == BackupFreshness.WEEKS_AGO ||
            freshness == BackupFreshness.MONTHS_AGO
}

object BackupStatus {

    /**
     * The single place the app asks the wall clock what time it is for backup wording. UI code calls
     * this instead of System.currentTimeMillis() so the quality bar stays honest too.
     */
    fun now(): Long = System.currentTimeMillis()

    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 60 * MINUTE_MS
    private const val DAY_MS = 24 * HOUR_MS

    /**
     * @param signedIn whether a Google account is linked
     * @param lastBackupAtMillis epoch millis of the last successful cloud write, 0 when none
     * @param nowMillis the clock, injected so tests do not sleep
     */
    fun describe(
        signedIn: Boolean,
        lastBackupAtMillis: Long,
        nowMillis: Long
    ): BackupStatusDescriptor {
        if (!signedIn) return BackupStatusDescriptor(BackupFreshness.NOT_CONNECTED)
        if (lastBackupAtMillis <= 0L) return BackupStatusDescriptor(BackupFreshness.NEVER)

        // A clock that moved backwards (timezone switch, manual change) must not produce "-3 h ago".
        val age = (nowMillis - lastBackupAtMillis).coerceAtLeast(0L)

        return when {
            // Under an hour is still "just now": telling someone their backup is "0 h old" or
            // "1 h old" a few minutes after it ran overstates the staleness.
            age < HOUR_MS -> BackupStatusDescriptor(BackupFreshness.JUST_NOW)
            age < DAY_MS -> BackupStatusDescriptor(
                BackupFreshness.HOURS_AGO,
                (age / HOUR_MS).coerceAtLeast(1L)
            )

            age < 7 * DAY_MS -> BackupStatusDescriptor(BackupFreshness.DAYS_AGO, age / DAY_MS)
            age < 30 * DAY_MS -> BackupStatusDescriptor(BackupFreshness.WEEKS_AGO, age / (7 * DAY_MS))
            else -> BackupStatusDescriptor(BackupFreshness.MONTHS_AGO, age / (30 * DAY_MS))
        }
    }
}

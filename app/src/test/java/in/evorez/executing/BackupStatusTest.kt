package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.BackupFreshness
import `in`.evorez.executing.domain.engine.BackupStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The backup label is the only place the app tells the user their data is safe, so every boundary
 * here is pinned: signed out, never written, "just now", the hour/day/week/month cutovers, and a
 * clock that jumped backwards.
 */
class BackupStatusTest {

    private val now = 1_800_000_000_000L
    private val hour = 60L * 60L * 1_000L
    private val day = 24L * hour

    @Test
    fun `no account means no cloud claim at all`() {
        val d = BackupStatus.describe(signedIn = false, lastBackupAtMillis = 0L, nowMillis = now)
        assertEquals(BackupFreshness.NOT_CONNECTED, d.freshness)
        assertFalse(d.needsAmount)
    }

    @Test
    fun `signed in but never written says never, not ready`() {
        val d = BackupStatus.describe(signedIn = true, lastBackupAtMillis = 0L, nowMillis = now)
        assertEquals(BackupFreshness.NEVER, d.freshness)
        assertEquals(0L, d.amount)
        assertFalse("'never' must not ask for a number", d.needsAmount)
    }

    @Test
    fun `a write seconds ago is just now`() {
        val d = BackupStatus.describe(true, now - 30_000L, now)
        assertEquals(BackupFreshness.JUST_NOW, d.freshness)
    }

    @Test
    fun `under the hour mark stays just now, it does not say zero hours`() {
        val d = BackupStatus.describe(true, now - hour / 2, now)
        assertEquals(BackupFreshness.JUST_NOW, d.freshness)
    }

    @Test
    fun `one hour old floors to one hour, never to zero`() {
        val d = BackupStatus.describe(true, now - (hour + hour / 2), now)
        assertEquals(BackupFreshness.HOURS_AGO, d.freshness)
        assertEquals(1L, d.amount)
        assertTrue(d.needsAmount)
    }

    @Test
    fun `the day boundary switches from hours to days`() {
        val justUnder = BackupStatus.describe(true, now - (day - hour), now)
        assertEquals(BackupFreshness.HOURS_AGO, justUnder.freshness)
        assertEquals(23L, justUnder.amount)

        val justOver = BackupStatus.describe(true, now - day, now)
        assertEquals(BackupFreshness.DAYS_AGO, justOver.freshness)
        assertEquals(1L, justOver.amount)
    }

    @Test
    fun `six days is still days and seven days becomes weeks`() {
        assertEquals(BackupFreshness.DAYS_AGO, BackupStatus.describe(true, now - 6 * day, now).freshness)
        val week = BackupStatus.describe(true, now - 7 * day, now)
        assertEquals(BackupFreshness.WEEKS_AGO, week.freshness)
        assertEquals(1L, week.amount)
    }

    @Test
    fun `twenty nine days is weeks and thirty becomes months`() {
        val fourWeeks = BackupStatus.describe(true, now - 29 * day, now)
        assertEquals(BackupFreshness.WEEKS_AGO, fourWeeks.freshness)
        assertEquals(4L, fourWeeks.amount)

        val month = BackupStatus.describe(true, now - 30 * day, now)
        assertEquals(BackupFreshness.MONTHS_AGO, month.freshness)
        assertEquals(1L, month.amount)
    }

    @Test
    fun `a clock that moved backwards reports just now instead of a negative age`() {
        val d = BackupStatus.describe(true, now + 3 * day, now)
        assertEquals(BackupFreshness.JUST_NOW, d.freshness)
    }
}

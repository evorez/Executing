package `in`.evorez.executing

import `in`.evorez.executing.data.cloud.CloudFailureAction
import `in`.evorez.executing.data.cloud.CloudFailurePolicy
import `in`.evorez.executing.data.cloud.RemoteCloudError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P1 · expired authorization handling.
 *
 * The bug this pins: an expired grant used to be classified as "waiting for network" and retried,
 * while `driveAuthorized` stayed true — so the UI showed Drive as connected and the scheduler kept
 * waking up to fail. Every error now has exactly one action, and only a re-auth clears the flag.
 *
 * Written, not run: this workspace has no JDK. CI runs it.
 */
class CloudFailurePolicyTest {

    @Test
    fun `expired token asks the user to reconnect`() {
        assertEquals(CloudFailureAction.REAUTHORIZE, CloudFailurePolicy.actionFor(RemoteCloudError.Unauthorized()))
        assertTrue(CloudFailurePolicy.requiresUserReauthorization(RemoteCloudError.Unauthorized()))
    }

    @Test
    fun `expired token is never classified as retryable`() {
        assertFalse(
            "a dead grant must not be retried into the ground",
            CloudFailurePolicy.actionFor(RemoteCloudError.Unauthorized()) == CloudFailureAction.RETRY
        )
    }

    @Test
    fun `revoked consent is a re-auth too`() {
        assertEquals(
            CloudFailureAction.REAUTHORIZE,
            CloudFailurePolicy.actionFor(RemoteCloudError.InsufficientDriveConsent())
        )
    }

    @Test
    fun `transient network failures stay retryable`() {
        assertEquals(
            CloudFailureAction.RETRY,
            CloudFailurePolicy.actionFor(RemoteCloudError.NetworkOrTransient("timeout"))
        )
        assertFalse(
            CloudFailurePolicy.requiresUserReauthorization(RemoteCloudError.NetworkOrTransient("timeout"))
        )
    }

    @Test
    fun `full quota is reported, not retried and not a re-auth`() {
        val error = RemoteCloudError.QuotaExceeded()
        assertEquals(CloudFailureAction.REPORT, CloudFailurePolicy.actionFor(error))
        assertFalse(CloudFailurePolicy.requiresUserReauthorization(error))
    }

    @Test
    fun `missing file and rejected payload are reported`() {
        assertEquals(CloudFailureAction.REPORT, CloudFailurePolicy.actionFor(RemoteCloudError.NotFound()))
        assertEquals(CloudFailureAction.REPORT, CloudFailurePolicy.actionFor(RemoteCloudError.Rejected("bad payload")))
    }

    @Test
    fun `every known error maps to exactly one action`() {
        val all = listOf(
            RemoteCloudError.Unauthorized(),
            RemoteCloudError.InsufficientDriveConsent(),
            RemoteCloudError.QuotaExceeded(),
            RemoteCloudError.NotFound(),
            RemoteCloudError.NetworkOrTransient("x"),
            RemoteCloudError.Rejected("x")
        )
        val actions = all.map { CloudFailurePolicy.actionFor(it) }
        assertEquals(all.size, actions.size)
        assertEquals(
            "only the two grant errors may ask for a reconnect",
            2,
            actions.count { it == CloudFailureAction.REAUTHORIZE }
        )
        assertEquals(1, actions.count { it == CloudFailureAction.RETRY })
        assertEquals(3, actions.count { it == CloudFailureAction.REPORT })
    }
}

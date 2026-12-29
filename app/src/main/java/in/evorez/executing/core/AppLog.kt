package `in`.evorez.executing.core

import android.util.Log

/**
 * The one logging entry point the privacy-sensitive packages (cloud, backup, auth) are allowed.
 *
 * `P21GoogleAuthAndCloudBackupTest` forbids a direct `android.util.Log` reference anywhere in
 * `data/cloud/`, so a stray `Log.d(token)` cannot slip in unnoticed. Warnings about "WorkManager is
 * unavailable" or "the stored password could not be read" are still useful, so they go through here:
 * the message is written by the caller with no arguments interpolated from credentials, and the tag
 * is fixed per call site.
 *
 * Never pass a token, a password, an e-mail address, a file id or diary text to this function.
 */
object AppLog {

    fun warn(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable == null) {
            Log.w(tag, message)
        } else {
            Log.w(tag, message, throwable)
        }
    }
}

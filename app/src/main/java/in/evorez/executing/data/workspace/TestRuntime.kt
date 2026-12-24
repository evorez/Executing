package `in`.evorez.executing.data.workspace

import android.os.Build

/**
 * Sprint 1 (Option B) — guard against the workspace machinery running inside a JVM test harness.
 *
 * Switching an account workspace ends with a deliberate `Process.killProcess()` so every Room
 * handle is rebuilt. Under Robolectric that main-looper runnable would be executed *in the JUnit
 * JVM itself*, killing the test worker: the suite then never terminates (it hit CI's 60-minute cap
 * while lint finished in minutes). A unit test must never be able to restart the process it runs in,
 * and it must never open a real account workspace.
 *
 * Detection is reflection-based and positive-only: `org.robolectric.Robolectric` exists on the unit
 * test classpath and never on a device or in an instrumented APK. `Build.FINGERPRINT` is the second
 * signal, because Robolectric reports itself there too.
 */
object TestRuntime {

    /** `true` when this process is a JVM/Robolectric unit-test run rather than the real app. */
    val isJvmTestRun: Boolean by lazy {
        val fingerprint = runCatching { Build.FINGERPRINT.orEmpty() }.getOrDefault("")
        fingerprint.contains("robolectric", ignoreCase = true) ||
            runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess
    }
}

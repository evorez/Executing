package `in`.evorez.executing.core

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The scope for work that must outlive the component that started it — a broadcast receiver's
 * `goAsync()` job, a widget refresh, an alarm reschedule.
 *
 * Why this exists: these call sites used `CoroutineScope(Dispatchers.IO).launch { … }`. A bare
 * scope has no `CoroutineExceptionHandler`, so anything thrown outside the (sometimes absent) inner
 * `try` became an **uncaught** exception — which on Android kills the process, and in a JVM test run
 * is recorded and reported against whatever test starts next (`UncaughtExceptionsBeforeTest`).
 * A supervisor job keeps one failed task from cancelling the others, and every failure is logged
 * once, through [AppLog], instead of vanishing or crashing.
 */
object BackgroundWork {

    private val handler = CoroutineExceptionHandler { _, throwable ->
        AppLog.warn("BackgroundWork", "background task failed", throwable)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + handler)

    fun launch(block: suspend CoroutineScope.() -> Unit): Job = scope.launch(block = block)
}

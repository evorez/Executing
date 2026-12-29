package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/**
 * A bare `CoroutineScope(...)` has **no** exception handler, so anything thrown inside its `launch`
 * blocks is uncaught: a process crash on a device, and a stray failure reported against whatever
 * test starts next in a JVM run (the `UncaughtExceptionsBeforeTest` family that kept hitting the
 * release variant in a different order from debug).
 *
 * The rule this class enforces is therefore mechanical: every app-lifetime scope must be built with
 * `BackgroundWork.exceptionHandler`, and every fire-and-forget task inside `CloudAccountController`
 * must go through `launchSafely` — which logs the failure and clears the busy state — instead of
 * calling `scope.launch` directly.
 */
class CoroutineScopeHygieneTest {

    private val root: File = run {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile ?: cwd
    }

    private fun sources(): List<File> =
        File(root, "app/src/main/java").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun `every app-lifetime coroutine scope carries the logging exception handler`() {
        val offenders = mutableListOf<String>()

        sources().filter { it.name != "BackgroundWork.kt" }.forEach { file ->
            file.readLines().forEach { line ->
                val declaresScope = line.contains("= CoroutineScope(") || line.contains("CoroutineScope(SupervisorJob()")
                // Compose-owned scopes are cancelled with the composition and cannot outlive it.
                val composable = line.contains("rememberCoroutineScope")
                if (declaresScope && !composable && !line.contains("BackgroundWork")) {
                    offenders += "${file.name}: ${line.trim()}"
                }
            }
        }

        assertWithMessage("scopes without an exception handler").that(offenders).isEmpty()
    }

    @Test
    fun `cloud account work never launches on the raw injected scope`() {
        val controller = File(
            root,
            "app/src/main/java/in/evorez/executing/data/cloud/CloudAccountController.kt"
        ).readText()

        // Exactly one raw launch: the body of launchSafely itself.
        assertThat(controller.split("scope.launch {").size - 1).isEqualTo(1)
        assertThat(controller).contains("private fun launchSafely(block: suspend CoroutineScope.() -> Unit): Job")
        assertThat(controller.split("launchSafely {").size - 1).isAtLeast(15)
        // Failed tasks are logged once, through the single logging entry point.
        assertThat(controller).contains("AppLog.warn(TAG, \"cloud account task failed\", failure)")
    }

    @Test
    fun `broadcast receivers and services use the shared supervised scope`() {
        val files = listOf(
            "app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt",
            "app/src/main/java/in/evorez/executing/platform/notifications/AlarmRingingService.kt",
            "app/src/main/java/in/evorez/executing/widget/LauncherWidgetBindings.kt"
        )
        files.forEach { path ->
            val body = File(root, path).readText()
            assertWithMessage(path).that(body).contains("BackgroundWork.launch")
            assertWithMessage(path).that(body.contains("CoroutineScope(Dispatchers.IO).launch")).isFalse()
        }
    }

    @Test
    fun `the shared scope is supervised so one failure cannot cancel the rest`() {
        val helper = File(root, "app/src/main/java/in/evorez/executing/core/BackgroundWork.kt").readText()

        assertThat(helper).contains("SupervisorJob()")
        assertThat(helper).contains("CoroutineExceptionHandler")
        assertThat(helper).contains("AppLog.warn(")
        assertThat(helper).contains("val exceptionHandler")
    }
}

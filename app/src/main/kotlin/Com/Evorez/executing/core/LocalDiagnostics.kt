package Com.Evorez.executing.core

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.File

/** A small on-device diagnostic trail. Nothing is uploaded or shared automatically. */
@Serializable
data class DiagnosticEvent(
    val timestampEpochMilli: Long,
    val kind: String,
    val message: String,
    val detail: String = "",
) {
    val fatal: Boolean get() = kind == KIND_FATAL

    companion object {
        const val KIND_CAUGHT = "CAUGHT"
        const val KIND_FATAL = "FATAL"
    }
}

@Serializable
private data class DiagnosticLog(
    val events: List<DiagnosticEvent> = emptyList(),
)

data class DiagnosticSnapshot(
    val events: List<DiagnosticEvent> = emptyList(),
) {
    val caughtCount: Int get() = events.count { it.kind == DiagnosticEvent.KIND_CAUGHT }
    val latestFatal: DiagnosticEvent? get() = events.lastOrNull { it.fatal }
    val logText: String
        get() = if (events.isEmpty()) {
            "No diagnostic events recorded."
        } else {
            events.joinToString("\n\n") { event ->
                buildString {
                    append(event.kind)
                    append(" · ")
                    append(event.timestampEpochMilli)
                    append("\n")
                    append(event.message)
                    if (event.detail.isNotBlank()) {
                        append("\n")
                        append(event.detail)
                    }
                }
            }
        }
    val crashText: String
        get() = latestFatal?.let { fatal ->
            "${fatal.message}\n${fatal.detail}"
        } ?: "No fatal crashes recorded."
}

object LocalDiagnostics {
    private const val MAX_EVENTS = 50
    private const val FILE_NAME = "local-diagnostics.json"

    @Volatile
    private var file: File? = null
    private var installed = false

    @Synchronized
    fun install(context: Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        file = target
        if (installed) return
        installed = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            record(
                kind = DiagnosticEvent.KIND_FATAL,
                message = "Uncaught exception on ${thread.name}",
                detail = error.stackTraceToString(),
            )
            previous?.uncaughtException(thread, error)
        }
    }

    @Synchronized
    fun caught(message: String, error: Throwable? = null) {
        record(
            kind = DiagnosticEvent.KIND_CAUGHT,
            message = message,
            detail = error?.stackTraceToString().orEmpty(),
        )
    }

    @Synchronized
    fun snapshot(): DiagnosticSnapshot {
        val stored = readFile()
        return DiagnosticSnapshot(stored.events.takeLast(MAX_EVENTS))
    }

    @Synchronized
    fun clear() {
        writeFile(DiagnosticLog())
    }

    @Synchronized
    private fun record(kind: String, message: String, detail: String) {
        val event = DiagnosticEvent(
            timestampEpochMilli = System.currentTimeMillis(),
            kind = kind,
            message = message.take(300),
            detail = detail.take(12_000),
        )
        val next = (readFile().events + event).takeLast(MAX_EVENTS)
        writeFile(DiagnosticLog(next))
    }

    private fun readFile(): DiagnosticLog {
        val target = file ?: return DiagnosticLog()
        if (!target.exists()) return DiagnosticLog()
        return runCatching {
            LedgerJson.decodeFromString<DiagnosticLog>(target.readText())
        }.getOrDefault(DiagnosticLog())
    }

    private fun writeFile(log: DiagnosticLog) {
        val target = file ?: return
        runCatching {
            target.writeText(LedgerJson.encodeToString(log))
        }
    }
}

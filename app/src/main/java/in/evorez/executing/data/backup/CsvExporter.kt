package `in`.evorez.executing.data.backup

import `in`.evorez.executing.data.db.ExecutingDatabase

object CsvExporter {

    suspend fun exportHabitsAndLogsCsv(db: ExecutingDatabase): String {
        val habits = db.habitDao().getAllHabits().associateBy { it.id }
        val logs = db.habitLogDao().getAllLogs().sortedByDescending { it.dateIso }
        return buildString {
            appendLine("record_type,date,habit_name,category,habit_type,state,value,unit,target,note")
            logs.forEach { log ->
                val h = habits[log.habitId]
                appendLine(
                    listOf(
                        "HABIT_LOG",
                        log.dateIso,
                        h?.name ?: "Habit #${log.habitId}",
                        h?.category ?: "",
                        h?.type?.name ?: "",
                        log.state.name,
                        log.recordedValue.toString(),
                        h?.unit ?: "",
                        h?.targetValue?.toString() ?: "",
                        log.note
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            db.focusSessionDao().getAllSessions().forEach { s ->
                appendLine(
                    listOf(
                        "FOCUS_SESSION",
                        s.dateIso,
                        s.label.ifBlank { s.mode.name },
                        s.phase.name,
                        s.mode.name,
                        if (s.completed) "COMPLETED" else "STOPPED",
                        (s.elapsedSeconds / 60.0).toString(),
                        "min",
                        (s.plannedSeconds / 60.0).toString(),
                        ""
                    ).joinToString(",") { csvEscape(it) }
                )
            }
        }
    }

    fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}

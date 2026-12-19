package `in`.evorez.executing.data.backup

import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.security.SelectiveFieldProtector

object CsvExporter {

    suspend fun exportHabitsAndLogsCsv(
        db: ExecutingDatabase,
        fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector()
    ): String {
        val habits = db.habitDao().getAllHabits()
            .map(fieldProtector::unprotectHabit)
            .associateBy { it.id }
        val logs = db.habitLogDao().getAllLogs()
            .map(fieldProtector::unprotectHabitLog)
            .sortedByDescending { it.dateIso }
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

    private val NUMERIC_LITERAL_REGEX = Regex("^[+-]?\\d+(?:\\.\\d+)?$")

    fun csvEscape(value: String): String {
        val neutralized = neutralizeFormulaInjection(value)
        val needsQuotes = neutralized.contains(',') ||
            neutralized.contains('"') ||
            neutralized.contains('\n') ||
            neutralized.contains('\r')
        val escaped = neutralized.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun neutralizeFormulaInjection(value: String): String {
        if (value.isEmpty()) return value
        val trimmedStart = value.trimStart()
        if (NUMERIC_LITERAL_REGEX.matches(trimmedStart)) {
            return value
        }
        val firstChar = value[0]
        val trimmedFirst = trimmedStart.firstOrNull()
        val isDangerous = firstChar == '\t' ||
            firstChar == '\r' ||
            firstChar == '=' ||
            firstChar == '+' ||
            firstChar == '-' ||
            firstChar == '@' ||
            trimmedFirst == '=' ||
            trimmedFirst == '+' ||
            trimmedFirst == '-' ||
            trimmedFirst == '@'
        return if (isDangerous) "'$value" else value
    }
}

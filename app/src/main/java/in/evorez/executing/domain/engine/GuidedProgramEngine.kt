package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class ProgramProgressSummary(
    val completedDaysCount: Int,
    val skippedDaysCount: Int,
    val recoveryDaysCount: Int,
    val currentDayIndex: Int,
    val durationDays: Int,
    val progressFraction: Float,
    val isCompleted: Boolean,
    val daysUntilStart: Int = 0
)

/**
 * Pure state machine & progress calculator for Guided Programs.
 */
object GuidedProgramEngine {
    const val STATUS_ACTIVE = "ACTIVE"
    const val STATUS_PAUSED = "PAUSED"
    const val STATUS_COMPLETED = "COMPLETED"
    const val STATUS_LEFT = "LEFT"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun parseIntCsv(csv: String): Set<Int> {
        if (csv.isBlank()) return emptySet()
        return csv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }.toSortedSet()
    }

    fun formatIntCsv(values: Set<Int>): String = values.sorted().joinToString(",")

    fun parseLongCsv(csv: String): List<Long> {
        if (csv.isBlank()) return emptyList()
        return csv.split(",").mapNotNull { it.trim().toLongOrNull() }.filter { it > 0L }.distinct()
    }

    fun formatLongCsv(values: List<Long>): String = values.filter { it > 0L }.distinct().joinToString(",")

    fun decodeReflections(raw: String): Map<Int, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, String>>(raw)
                .mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }
                .toMap()
        }.getOrDefault(emptyMap())
    }

    fun encodeReflections(map: Map<Int, String>): String {
        val stringMap = map.entries.associate { it.key.toString() to it.value }
        return json.encodeToString(stringMap)
    }

    fun startEnrollment(
        program: GuidedProgramDefinition,
        durationDays: Int = program.defaultDurationDays,
        startDateIso: String = SystemExecutingClock.today().toString(),
        linkedHabitIds: List<Long> = emptyList(),
        targetScalePercent: Int = 100,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): GuidedProgramEnrollmentEntity {
        val safeDuration = if (durationDays in program.supportedDurations) durationDays else program.defaultDurationDays
        return GuidedProgramEnrollmentEntity(
            programId = program.id,
            status = STATUS_ACTIVE,
            startDateIso = startDateIso,
            durationDays = safeDuration,
            currentDayIndex = 1,
            dailyTargetScalePercent = targetScalePercent.coerceIn(50, 150),
            linkedHabitIdsCsv = formatLongCsv(linkedHabitIds),
            completedDaysCsv = "",
            skippedDaysCsv = "",
            recoveryDaysCsv = "",
            weeklyReflectionsJson = "{}",
            startedAtMillis = nowMillis,
            pausedAtMillis = null,
            completedAtMillis = null,
            updatedAtMillis = nowMillis
        )
    }

    fun resolveScheduledDayIndex(
        enrollment: GuidedProgramEnrollmentEntity,
        today: LocalDate = SystemExecutingClock.today()
    ): Int {
        if (enrollment.status == STATUS_PAUSED) return enrollment.currentDayIndex.coerceIn(1, enrollment.durationDays)
        val start = runCatching { LocalDate.parse(enrollment.startDateIso) }.getOrNull() ?: return enrollment.currentDayIndex
        val elapsed = ChronoUnit.DAYS.between(start, today).toInt() + 1
        return elapsed.coerceIn(1, enrollment.durationDays)
    }

    fun summarize(
        enrollment: GuidedProgramEnrollmentEntity,
        today: LocalDate = SystemExecutingClock.today()
    ): ProgramProgressSummary {
        val completed = parseIntCsv(enrollment.completedDaysCsv)
        val skipped = parseIntCsv(enrollment.skippedDaysCsv)
        val recovery = parseIntCsv(enrollment.recoveryDaysCsv)
        val doneTotal = (completed + recovery).size
        val start = runCatching { LocalDate.parse(enrollment.startDateIso) }.getOrNull()
        val daysUntilStart = if (start != null && start.isAfter(today)) {
            ChronoUnit.DAYS.between(today, start).toInt().coerceAtLeast(0)
        } else 0
        val curDay = resolveScheduledDayIndex(enrollment, today)
        val frac = if (enrollment.durationDays <= 0) 0f else (doneTotal.toFloat() / enrollment.durationDays.toFloat()).coerceIn(0f, 1f)
        val isDone = enrollment.status == STATUS_COMPLETED || doneTotal >= enrollment.durationDays
        return ProgramProgressSummary(
            completedDaysCount = completed.size,
            skippedDaysCount = skipped.size,
            recoveryDaysCount = recovery.size,
            currentDayIndex = curDay,
            durationDays = enrollment.durationDays,
            progressFraction = frac,
            isCompleted = isDone,
            daysUntilStart = daysUntilStart
        )
    }

    fun markDayCompleted(
        enrollment: GuidedProgramEnrollmentEntity,
        dayIndex: Int,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): GuidedProgramEnrollmentEntity {
        val safeDay = dayIndex.coerceIn(1, enrollment.durationDays)
        val program = GuidedProgramCatalog.byId(enrollment.programId)
        val completed = parseIntCsv(enrollment.completedDaysCsv).toMutableSet()
        val skipped = parseIntCsv(enrollment.skippedDaysCsv).toMutableSet()
        val recovery = parseIntCsv(enrollment.recoveryDaysCsv).toMutableSet()
        skipped.remove(safeDay)
        if (program?.isRecoveryDay(safeDay) == true) {
            recovery.add(safeDay)
        } else {
            completed.add(safeDay)
        }
        val nextTotal = (completed + recovery).size
        val finished = nextTotal >= enrollment.durationDays
        val nextStatus = if (finished) STATUS_COMPLETED else STATUS_ACTIVE
        return enrollment.copy(
            status = nextStatus,
            currentDayIndex = resolveScheduledDayIndex(enrollment, today),
            completedDaysCsv = formatIntCsv(completed),
            skippedDaysCsv = formatIntCsv(skipped),
            recoveryDaysCsv = formatIntCsv(recovery),
            completedAtMillis = if (finished) (enrollment.completedAtMillis ?: nowMillis) else null,
            updatedAtMillis = nowMillis
        )
    }

    fun markDaySkipped(
        enrollment: GuidedProgramEnrollmentEntity,
        dayIndex: Int,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): GuidedProgramEnrollmentEntity {
        val safeDay = dayIndex.coerceIn(1, enrollment.durationDays)
        val completed = parseIntCsv(enrollment.completedDaysCsv).toMutableSet()
        val skipped = parseIntCsv(enrollment.skippedDaysCsv).toMutableSet()
        val recovery = parseIntCsv(enrollment.recoveryDaysCsv).toMutableSet()
        completed.remove(safeDay)
        recovery.remove(safeDay)
        skipped.add(safeDay)
        return enrollment.copy(
            completedDaysCsv = formatIntCsv(completed),
            skippedDaysCsv = formatIntCsv(skipped),
            recoveryDaysCsv = formatIntCsv(recovery),
            updatedAtMillis = nowMillis
        )
    }

    fun pause(
        enrollment: GuidedProgramEnrollmentEntity,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): GuidedProgramEnrollmentEntity = enrollment.copy(
        status = STATUS_PAUSED,
        currentDayIndex = resolveScheduledDayIndex(enrollment, today),
        pausedAtMillis = nowMillis,
        updatedAtMillis = nowMillis
    )

    fun resume(
        enrollment: GuidedProgramEnrollmentEntity,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): GuidedProgramEnrollmentEntity {
        val pausedAt = enrollment.pausedAtMillis
        val shiftedStartIso = if (pausedAt != null) {
            val pausedDate = java.time.Instant.ofEpochMilli(pausedAt)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
            val pausedDays = ChronoUnit.DAYS.between(pausedDate, today).coerceAtLeast(0L)
            val origStart = runCatching { LocalDate.parse(enrollment.startDateIso) }.getOrNull()
            if (origStart != null) origStart.plusDays(pausedDays).toString() else enrollment.startDateIso
        } else {
            enrollment.startDateIso
        }
        return enrollment.copy(
            status = STATUS_ACTIVE,
            startDateIso = shiftedStartIso,
            pausedAtMillis = null,
            updatedAtMillis = nowMillis
        )
    }

    fun leavePreserveHistory(enrollment: GuidedProgramEnrollmentEntity, nowMillis: Long = SystemExecutingClock.nowMillis()): GuidedProgramEnrollmentEntity =
        enrollment.copy(status = STATUS_LEFT, updatedAtMillis = nowMillis)

    fun restart(enrollment: GuidedProgramEnrollmentEntity, startDateIso: String, nowMillis: Long = SystemExecutingClock.nowMillis()): GuidedProgramEnrollmentEntity =
        enrollment.copy(
            status = STATUS_ACTIVE,
            startDateIso = startDateIso,
            currentDayIndex = 1,
            completedDaysCsv = "",
            skippedDaysCsv = "",
            recoveryDaysCsv = "",
            weeklyReflectionsJson = "{}",
            pausedAtMillis = null,
            completedAtMillis = null,
            updatedAtMillis = nowMillis
        )

    fun saveWeeklyReflection(
        enrollment: GuidedProgramEnrollmentEntity,
        weekNumber: Int,
        text: String,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): GuidedProgramEnrollmentEntity {
        val map = decodeReflections(enrollment.weeklyReflectionsJson).toMutableMap()
        map[weekNumber] = text.trim()
        return enrollment.copy(
            weeklyReflectionsJson = encodeReflections(map),
            updatedAtMillis = nowMillis
        )
    }

    const val BOOK_CHALLENGE_PREFIX = "book_challenge_"

    fun bookChallengeProgramId(bookId: String): String = "$BOOK_CHALLENGE_PREFIX$bookId"

    fun isBookChallengeProgramId(programId: String): Boolean = programId.startsWith(BOOK_CHALLENGE_PREFIX)

    fun toGuidedProgramDefinition(book: `in`.evorez.executing.domain.model.BookContent): GuidedProgramDefinition {
        val prompts = book.sevenDayPlan
            .sortedBy { it.day }
            .map { "${it.phaseLabel}: ${it.action}" }
            .ifEmpty {
                listOf(
                    "Observe your current baseline for ${book.title}",
                    "Simplify one environment friction point",
                    "Prepare tonight for tomorrow's priority",
                    "Practice one core principle for 15 minutes",
                    "Repeat the minimum viable habit cleanly",
                    "Reflect on what worked and what felt forced",
                    "Review your 7-day notes and keep one enduring habit"
                )
            }
        val avgMin = book.sevenDayPlan.map { it.suggestedMinutes }.average()
            .let { if (it.isNaN() || it <= 0) 15 else it.toInt() }
        return GuidedProgramDefinition(
            id = bookChallengeProgramId(book.id),
            title = "${book.title} — 7-Day Action Plan",
            summary = "Turn ideas from ${book.title} by ${book.author} into seven concrete daily actions.",
            category = book.category.label,
            defaultDurationDays = 7,
            supportedDurations = listOf(7),
            estimatedDailyMinutes = avgMin,
            stages = listOf(
                ProgramStageDefinition(
                    weekNumber = 1,
                    title = "7-Day Applied Challenge",
                    focusTheme = book.author,
                    baseMinutes = avgMin,
                    dailyPrompts = prompts
                )
            ),
            completionAchievementTitle = "${book.title} Practitioner"
        )
    }
}

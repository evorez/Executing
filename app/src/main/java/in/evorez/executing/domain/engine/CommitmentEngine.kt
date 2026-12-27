package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.HabitDayState
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
enum class AccountabilityKind(val label: String) {
    NON_FINANCIAL_RESET("Non-Financial Reset"),
    VOLUNTARY_DONATION_REMINDER("Voluntary Donation Reminder"),
    CUSTOM_ACCOUNTABILITY("Custom Accountability")
}

/**
 * Structured voluntary accountability & donation-reminder metadata per habit.
 * Strictly reminder-only: zero payment SDKs, zero bank/card storage,
 * zero XP advantage, and zero compulsory penalties.
 */
@Serializable
data class AccountabilityCommitmentConfig(
    val habitId: Long,
    val kind: AccountabilityKind = AccountabilityKind.NON_FINANCIAL_RESET,
    val customWording: String = "",
    val optionalAmountLabel: String = "",
    val optionalCauseLabel: String = "",
    val deadlineDays: Int = 1,
    val isNonFinancial: Boolean = true
)

data class AccountabilityPreset(
    val id: String,
    val title: String,
    val kind: AccountabilityKind,
    val defaultWording: String,
    val isNonFinancial: Boolean
)

object AccountabilityPresetCatalog {
    val PRESETS: List<AccountabilityPreset> = listOf(
        AccountabilityPreset(
            id = "extra_focus_15",
            title = "15m Extra Focus",
            kind = AccountabilityKind.NON_FINANCIAL_RESET,
            defaultWording = "Complete a 15-minute extra Focus session",
            isNonFinancial = true
        ),
        AccountabilityPreset(
            id = "physical_reset",
            title = "20 Push-ups / Stretch",
            kind = AccountabilityKind.NON_FINANCIAL_RESET,
            defaultWording = "Do 20 push-ups or 10 minutes of mobility",
            isNonFinancial = true
        ),
        AccountabilityPreset(
            id = "reflection_note",
            title = "Reflection Note",
            kind = AccountabilityKind.NON_FINANCIAL_RESET,
            defaultWording = "Write a 3-sentence reflection on what got in the way",
            isNonFinancial = true
        ),
        AccountabilityPreset(
            id = "voluntary_donation_reminder",
            title = "Voluntary Donation Pledge",
            kind = AccountabilityKind.VOLUNTARY_DONATION_REMINDER,
            defaultWording = "Remind myself to make a voluntary donation to my chosen cause",
            isNonFinancial = false
        )
    )
}

data class CommitmentHistorySummary(
    val activeCount: Int = 0,
    val fulfilledCount: Int = 0,
    val dismissedCount: Int = 0,
    val totalCount: Int = 0
)

/**
 * Supportive voluntary Commitment Challenge engine:
 * - Triggers ONLY on genuine missed scheduled days (never on rest days, intentional skips, or Streak-Freeze-protected dates).
 * - Deduplicated strictly by (habitId, missedDateIso).
 * - Uses supportive, non-punitive phrasing and disables cleanly anytime.
 * - Strictly reminder-only with zero payments, zero XP boost, and zero compulsory penalties.
 */
object CommitmentEngine {

    const val STATUS_ACTIVE = "ACTIVE"
    const val STATUS_COMPLETED = "COMPLETED"
    const val STATUS_RESCHEDULED = "RESCHEDULED"
    const val STATUS_DISMISSED = "DISMISSED"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeConfigs(map: Map<Long, AccountabilityCommitmentConfig>): String {
        if (map.isEmpty()) return ""
        return json.encodeToString(map.entries.associate { it.key.toString() to it.value })
    }

    fun decodeConfigs(raw: String): Map<Long, AccountabilityCommitmentConfig> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, AccountabilityCommitmentConfig>>(raw)
                .mapNotNull { (k, v) -> k.toLongOrNull()?.let { id -> id to v } }
                .toMap()
        }.getOrDefault(emptyMap())
    }

    fun formatCommitmentText(
        habit: HabitEntity,
        config: AccountabilityCommitmentConfig?
    ): String {
        if (config == null) return habit.commitmentText.trim()
        val base = config.customWording.ifBlank { habit.commitmentText }.trim()
        if (base.isBlank()) return ""
        return when (config.kind) {
            AccountabilityKind.VOLUNTARY_DONATION_REMINDER -> {
                val amount = config.optionalAmountLabel.trim()
                val cause = config.optionalCauseLabel.trim()
                val detail = listOfNotNull(
                    amount.takeIf { it.isNotEmpty() },
                    cause.takeIf { it.isNotEmpty() }?.let { "to $it" }
                ).joinToString(" ")
                if (detail.isNotEmpty()) "$base ($detail · reminder only)" else "$base (reminder only)"
            }
            else -> base
        }
    }

    fun evaluateNewCommitments(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        existingChallenges: List<CommitmentChallengeEntity>,
        protectedDateIsos: Set<String>,
        commitmentsGlobalEnabled: Boolean,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis(),
        protectedDatesByHabit: Map<Long, Set<String>> = emptyMap(),
        accountabilityConfigs: Map<Long, AccountabilityCommitmentConfig> = emptyMap()
    ): List<CommitmentChallengeEntity> {
        if (!commitmentsGlobalEnabled) return emptyList()

        val logsByHabitDate = logs.associateBy { it.habitId to it.dateIso }
        val existingKeys = existingChallenges.map { it.habitId to it.missedDateIso }.toSet()
        val created = mutableListOf<CommitmentChallengeEntity>()

        // Check yesterday & day before yesterday for genuine eligible misses
        val checkDates = listOf(today.minusDays(1), today.minusDays(2))

        habits
            .filter { !it.isArchived && it.commitmentEnabled }
            .forEach { habit ->
                val cfg = accountabilityConfigs[habit.id]
                val resolvedText = formatCommitmentText(habit, cfg)
                if (resolvedText.isBlank()) return@forEach

                val habitProtected = protectedDatesByHabit[habit.id] ?: protectedDateIsos
                for (missedDate in checkDates) {
                    val missedIso = missedDate.toString()
                    if (missedIso in habitProtected) continue
                    if ((habit.id to missedIso) in existingKeys) continue

                    val state = HabitScheduleEngine.resolveDayState(
                        habit = habit,
                        date = missedDate,
                        log = logsByHabitDate[habit.id to missedIso],
                        today = today
                    )
                    if (state == HabitDayState.MISSED) {
                        val deadlineDays = (cfg?.deadlineDays ?: habit.commitmentDeadlineDays).coerceIn(1, 14)
                        val deadlineIso = today.plusDays((deadlineDays - 1).toLong()).toString()
                        created += CommitmentChallengeEntity(
                            habitId = habit.id,
                            habitNameSnapshot = habit.name,
                            missedDateIso = missedIso,
                            commitmentText = resolvedText,
                            deadlineDateIso = deadlineIso,
                            status = STATUS_ACTIVE,
                            reminderSent = false,
                            triggeredAtMillis = nowMillis,
                            resolvedAtMillis = null,
                            updatedAtMillis = nowMillis
                        )
                        break // At most one new commitment per habit per evaluation cycle
                    }
                }
            }
        return created
    }

    fun supportivePromptFor(
        challenge: CommitmentChallengeEntity,
        config: AccountabilityCommitmentConfig? = null
    ): String {
        val prefix = if (config?.kind == AccountabilityKind.VOLUNTARY_DONATION_REMINDER) {
            "Voluntary pledge reminder for ${challenge.habitNameSnapshot}"
        } else {
            "Reset option for ${challenge.habitNameSnapshot}"
        }
        return "$prefix: ${challenge.commitmentText}"
    }

    fun summarizeHistory(challenges: List<CommitmentChallengeEntity>): CommitmentHistorySummary =
        CommitmentHistorySummary(
            activeCount = challenges.count { it.status == STATUS_ACTIVE || it.status == STATUS_RESCHEDULED },
            fulfilledCount = challenges.count { it.status == STATUS_COMPLETED },
            dismissedCount = challenges.count { it.status == STATUS_DISMISSED },
            totalCount = challenges.size
        )

    fun completeChallenge(
        challenge: CommitmentChallengeEntity,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): CommitmentChallengeEntity = challenge.copy(
        status = STATUS_COMPLETED,
        resolvedAtMillis = nowMillis,
        updatedAtMillis = nowMillis
    )

    fun rescheduleChallenge(
        challenge: CommitmentChallengeEntity,
        extraDays: Int = 1,
        today: LocalDate = SystemExecutingClock.today(),
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): CommitmentChallengeEntity {
        val currentDeadline = challenge.deadlineDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
        val base = if (currentDeadline.isBefore(today)) today else currentDeadline
        val nextDeadline = base.plusDays(extraDays.coerceIn(1, 7).toLong()).toString()
        return challenge.copy(
            status = STATUS_RESCHEDULED,
            deadlineDateIso = nextDeadline,
            updatedAtMillis = nowMillis
        )
    }

    fun dismissChallenge(
        challenge: CommitmentChallengeEntity,
        nowMillis: Long = SystemExecutingClock.nowMillis()
    ): CommitmentChallengeEntity = challenge.copy(
        status = STATUS_DISMISSED,
        resolvedAtMillis = nowMillis,
        updatedAtMillis = nowMillis
    )
}

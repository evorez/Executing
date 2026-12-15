package com.evorez.executing.data.demo

import androidx.room.withTransaction
import com.evorez.executing.data.db.ExecutingDatabase
import com.evorez.executing.data.db.FocusSessionEntity
import com.evorez.executing.data.db.GoalEntity
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.JournalEntryEntity
import com.evorez.executing.data.db.MilestoneEntity
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.data.preferences.PreferencesRepository
import com.evorez.executing.domain.model.FocusModeType
import com.evorez.executing.domain.model.FocusSessionPhase
import com.evorez.executing.domain.model.GoalHorizon
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.JournalStyle
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetRewardsPersistedState
import com.evorez.executing.domain.rewards.PetRewardsStorageCodec
import com.evorez.executing.domain.rewards.PetSpeciesId
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Seeds a realistic 100-day streak demo workspace once on fresh install for Demo v1.0.0.0.
 * Never overwrites existing user data if habits or demo flag already exist.
 */
object DemoDataSeeder {

    const val DEMO_STREAK_DAYS = 100

    suspend fun seedIfNeeded(
        db: ExecutingDatabase,
        prefs: PreferencesRepository,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        if (prefs.isDemo100Seeded()) return false

        val existingHabits = db.habitDao().getAllHabits()
        if (existingHabits.isNotEmpty()) {
            prefs.markDemo100Seeded()
            return false
        }

        seedWorkspace(db = db, today = today)

        val petState = PetRewardsPersistedState(
            selectedSpecies = PetSpeciesId.CAT,
            petName = "Ginger",
            claimedBadgeDays = setOf(3, 7, 14, 30, 60),
            unlockedAccessoryIds = setOf(
                PetAccessoryId.TOY_BALL,
                PetAccessoryId.BELL,
                PetAccessoryId.SCARF
            ),
            disabledAccessoryIds = emptySet(),
            highestSeenStageIndex = 3,
            maxSeenEpochDay = today.toEpochDay(),
            premiumExpiresAtEpochDay = today.plusDays(7L).toEpochDay(),
            existingUserCatchupSeen = true
        )
        val encodedPetState = PetRewardsStorageCodec.encode(petState)

        prefs.update { current ->
            current.copy(
                onboardingCompleted = true,
                userName = current.userName.ifBlank { "Alex" },
                todayIntention = "Stay consistent on day 100 — lock in deep work.",
                todayIntentionDateIso = today.toString(),
                petRewardsStateJson = encodedPetState
            )
        }
        prefs.markDemo100Seeded()
        return true
    }

    /**
     * Pure Room population helper (also directly testable in JVM Robolectric unit tests).
     */
    suspend fun seedWorkspace(
        db: ExecutingDatabase,
        today: LocalDate = LocalDate.now()
    ) {
        val startIso = today.minusDays((DEMO_STREAK_DAYS - 1).toLong()).toString()
        val todayIso = today.toString()

        db.withTransaction {
            val goalSprintId = db.goalDao().insertGoal(
                GoalEntity(
                    title = "100-Day Consistency Sprint",
                    description = "Execute core daily discipline blocks for 100 straight days.",
                    horizon = GoalHorizon.MONTHLY,
                    targetDateIso = todayIso,
                    targetValue = 100.0,
                    currentValue = 100.0,
                    unit = "days",
                    isCompleted = true,
                    completedAtMillis = System.currentTimeMillis()
                )
            )
            val goalReadingId = db.goalDao().insertGoal(
                GoalEntity(
                    title = "Read 12 Deep Books",
                    description = "20+ pages every evening before winding down.",
                    horizon = GoalHorizon.LONG_TERM,
                    targetDateIso = today.plusDays(45).toString(),
                    targetValue = 12.0,
                    currentValue = 9.0,
                    unit = "books",
                    isCompleted = false
                )
            )

            db.goalDao().insertMilestones(
                listOf(
                    MilestoneEntity(goalId = goalSprintId, title = "First 7-Day Rhythm", isCompleted = true, sortOrder = 0),
                    MilestoneEntity(goalId = goalSprintId, title = "30-Day Habit Lock", isCompleted = true, sortOrder = 1),
                    MilestoneEntity(goalId = goalSprintId, title = "60-Day Momentum", isCompleted = true, sortOrder = 2),
                    MilestoneEntity(goalId = goalSprintId, title = "100-Day Milestone", isCompleted = true, sortOrder = 3),
                    MilestoneEntity(goalId = goalReadingId, title = "Books 1–3", isCompleted = true, sortOrder = 0),
                    MilestoneEntity(goalId = goalReadingId, title = "Books 4–6", isCompleted = true, sortOrder = 1),
                    MilestoneEntity(goalId = goalReadingId, title = "Books 7–9", isCompleted = true, sortOrder = 2),
                    MilestoneEntity(goalId = goalReadingId, title = "Books 10–12", isCompleted = false, sortOrder = 3)
                )
            )

            val deepWorkId = db.habitDao().insert(
                HabitEntity(
                    name = "Morning Deep Work",
                    description = "90m distraction-free priority block",
                    category = "Focus",
                    iconKey = "bolt",
                    colorKey = "ACCENT",
                    type = HabitType.BOOLEAN,
                    targetValue = 1.0,
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = startIso,
                    startTimeMinutes = 8 * 60,
                    durationMinutes = 90,
                    isTopThree = true,
                    linkedGoalId = goalSprintId,
                    sortOrder = 0
                )
            )
            val movementId = db.habitDao().insert(
                HabitEntity(
                    name = "Daily Movement",
                    description = "45m run, strength, or mobility session",
                    category = "Health",
                    iconKey = "run",
                    colorKey = "EMERALD",
                    type = HabitType.BOOLEAN,
                    targetValue = 1.0,
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = startIso,
                    startTimeMinutes = 7 * 60,
                    durationMinutes = 45,
                    isTopThree = true,
                    linkedGoalId = goalSprintId,
                    sortOrder = 1
                )
            )
            val readingId = db.habitDao().insert(
                HabitEntity(
                    name = "Evening Reading",
                    description = "20 pages before sleep",
                    category = "Growth",
                    iconKey = "book",
                    colorKey = "SAPPHIRE",
                    type = HabitType.NUMERICAL,
                    targetValue = 20.0,
                    unit = "pages",
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = startIso,
                    startTimeMinutes = 21 * 60,
                    durationMinutes = 30,
                    isTopThree = true,
                    linkedGoalId = goalReadingId,
                    sortOrder = 2
                )
            )
            val hydrationId = db.habitDao().insert(
                HabitEntity(
                    name = "Hydration Target",
                    description = "Drink 2.5L of water through the day",
                    category = "Health",
                    iconKey = "water",
                    colorKey = "AMETHYST",
                    type = HabitType.NUMERICAL,
                    targetValue = 2.5,
                    unit = "L",
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = startIso,
                    isTopThree = false,
                    sortOrder = 3
                )
            )

            // Seed 100 consecutive days (today.minusDays(99) .. today)
            val logs = ArrayList<HabitLogEntity>(DEMO_STREAK_DAYS * 4)
            for (offset in 0 until DEMO_STREAK_DAYS) {
                val date = today.minusDays(offset.toLong())
                val dateIso = date.toString()
                val dayEndMs = date.atTime(20, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

                logs += HabitLogEntity(
                    habitId = deepWorkId,
                    dateIso = dateIso,
                    state = HabitDayState.COMPLETED,
                    recordedValue = 1.0,
                    updatedAtMillis = dayEndMs
                )
                logs += HabitLogEntity(
                    habitId = movementId,
                    dateIso = dateIso,
                    state = HabitDayState.COMPLETED,
                    recordedValue = 1.0,
                    updatedAtMillis = dayEndMs
                )

                // Keep today's reading & hydration pending so user can interactively tick items today
                if (offset > 0) {
                    if (offset % 17 != 0) {
                        logs += HabitLogEntity(
                            habitId = readingId,
                            dateIso = dateIso,
                            state = HabitDayState.COMPLETED,
                            recordedValue = 22.0,
                            updatedAtMillis = dayEndMs
                        )
                    } else {
                        logs += HabitLogEntity(
                            habitId = readingId,
                            dateIso = dateIso,
                            state = HabitDayState.INTENTIONALLY_SKIPPED,
                            recordedValue = 0.0,
                            updatedAtMillis = dayEndMs
                        )
                    }
                    if (offset % 9 != 0) {
                        logs += HabitLogEntity(
                            habitId = hydrationId,
                            dateIso = dateIso,
                            state = HabitDayState.COMPLETED,
                            recordedValue = 2.5,
                            updatedAtMillis = dayEndMs
                        )
                    }
                }
            }
            db.habitLogDao().insertAll(logs)

            db.taskDao().insertAll(
                listOf(
                    TaskEntity(
                        title = "Celebrate 100-day milestone & claim 90d badge",
                        notes = "Check Rewards & Companion stage 4/4",
                        dateIso = todayIso,
                        isTopThree = true,
                        priorityOrder = 0,
                        isCompleted = false,
                        linkedGoalId = goalSprintId
                    ),
                    TaskEntity(
                        title = "Morning deep work sprint review",
                        dateIso = todayIso,
                        isTopThree = true,
                        priorityOrder = 1,
                        isCompleted = true,
                        completedAtMillis = System.currentTimeMillis(),
                        linkedHabitId = deepWorkId
                    ),
                    TaskEntity(
                        title = "Outline next 30-day roadmap",
                        dateIso = todayIso,
                        isTopThree = false,
                        priorityOrder = 2,
                        isCompleted = false
                    )
                )
            )

            val focusList = (1..10).map { idx ->
                val d = today.minusDays(idx.toLong())
                val startMs = d.atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
                val plannedSec = if (idx % 2 == 0) 45 * 60 else 25 * 60
                FocusSessionEntity(
                    dateIso = d.toString(),
                    mode = if (idx % 2 == 0) FocusModeType.COUNTDOWN else FocusModeType.POMODORO,
                    phase = FocusSessionPhase.WORK,
                    plannedSeconds = plannedSec,
                    elapsedSeconds = plannedSec,
                    startedAtMillis = startMs,
                    endedAtMillis = startMs + plannedSec * 1000L,
                    completed = true,
                    linkedHabitId = deepWorkId,
                    linkedGoalId = goalSprintId,
                    label = "Morning Deep Work"
                )
            }
            db.focusSessionDao().insertAll(focusList)

            db.journalDao().insertAll(
                listOf(
                    JournalEntryEntity(
                        dateIso = todayIso,
                        title = "Day 100 Reflection",
                        content = "100 consecutive days of showing up. Small daily blocks compounded far faster than intensity bursts.",
                        style = JournalStyle.DAILY_REFLECTION,
                        moodLevel = 5,
                        isDailyDebrief = true
                    ),
                    JournalEntryEntity(
                        dateIso = today.minusDays(1).toString(),
                        title = "Day 99 Check-In",
                        content = "Locked in 90 minutes of uninterrupted work before checking messages. Energy stayed steady all afternoon.",
                        style = JournalStyle.DAILY_REFLECTION,
                        moodLevel = 5,
                        isDailyDebrief = true
                    ),
                    JournalEntryEntity(
                        dateIso = today.minusDays(7).toString(),
                        title = "Weekly Momentum Note",
                        content = "Consistency felt automatic this week. Keeping Evening Reading capped at 20 pages removed friction.",
                        style = JournalStyle.GRATITUDE,
                        moodLevel = 4,
                        isDailyDebrief = false
                    )
                )
            )
        }
    }
}

package Com.Evorez.executing.data

import Com.Evorez.executing.core.BackupPayload
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.TaskSlot
import Com.Evorez.executing.core.TemplateInstantiator
import Com.Evorez.executing.core.WeeklyMetrics
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth

class ExecutingRepository(
    private val dao: ExecutingDao,
    private val settings: SettingsRepository,
) {
    // Habit management
    suspend fun addHabit(
        title: String,
        icon: String,
        cellMode: String = HabitCellMode.CHECK_CROSS,
        targetHint: String = "",
        valueFirst: Boolean = false,
    ) {
        dao.upsertHabit(
            HabitEntity(
                title = title.trim(),
                icon = icon.ifBlank { "•" },
                sortOrder = dao.maxHabitSortOrder() + 1,
                cellMode = cellMode,
                targetHint = targetHint.trim(),
                createdAtEpochDay = LocalDate.now().toEpochDay(),
                valueFirst = valueFirst && cellMode == HabitCellMode.TIME_OR_VALUE,
            ),
        )
    }

    suspend fun saveHabit(habit: HabitEntity) = dao.upsertHabit(habit)

    suspend fun archiveHabit(habit: HabitEntity, archived: Boolean = true) =
        dao.setHabitArchived(
            id = habit.id,
            archived = archived,
            atDay = if (archived) LocalDate.now().toEpochDay() else null,
        )

    suspend fun reorderHabit(habit: HabitEntity, direction: Int) {
        val habits = dao.observeHabits().first()
        val index = habits.indexOfFirst { it.id == habit.id }
        val target = index + direction
        if (index < 0 || target !in habits.indices) return
        val other = habits[target]
        dao.updateHabitSortOrder(habit.id, other.sortOrder)
        dao.updateHabitSortOrder(other.id, habit.sortOrder)
    }

    // Habit cells
    suspend fun cycleHabitLog(habit: HabitEntity, epochDay: Long) {
        val current = dao.habitLogOnce(habit.id, epochDay)
        when (current?.status) {
            null -> dao.upsertHabitLog(HabitLogEntity(habit.id, epochDay, HabitStatus.DONE))
            HabitStatus.DONE -> dao.upsertHabitLog(
                current.copy(status = HabitStatus.MISSED),
            )
            HabitStatus.MISSED -> dao.upsertHabitLog(
                current.copy(status = HabitStatus.SKIPPED),
            )
            HabitStatus.SKIPPED -> dao.deleteHabitLog(current)
            else -> dao.upsertHabitLog(current.copy(status = HabitStatus.DONE))
        }
    }

    suspend fun setHabitLog(habit: HabitEntity, epochDay: Long, status: String?, shortValue: String) {
        val value = shortValue.trim()
        if (status == null || status !in setOf(HabitStatus.DONE, HabitStatus.MISSED, HabitStatus.SKIPPED)) {
            dao.habitLogOnce(habit.id, epochDay)?.let { dao.deleteHabitLog(it) }
            return
        }
        dao.upsertHabitLog(
            HabitLogEntity(
                habitId = habit.id,
                epochDay = epochDay,
                status = status,
                shortValue = value,
            ),
        )
    }

    // Time blocks and templates
    suspend fun loadTemplateForDay(epochDay: Long, overwrite: Boolean = false): Boolean {
        val existing = dao.timeBlocksOnce(epochDay)
        if (existing.isNotEmpty() && !overwrite) return false
        if (existing.isNotEmpty()) dao.deleteTimeBlocksForDay(epochDay)
        val templates = dao.templatesOnce(DateLedger.isWeekend(epochDay))
        val rows = TemplateInstantiator.instantiate(templates, epochDay, emptyList())
        if (rows.isEmpty()) return false
        dao.upsertTimeBlocks(rows)
        return true
    }

    suspend fun saveTodayAsTemplate(epochDay: Long) {
        val isWeekend = DateLedger.isWeekend(epochDay)
        val blocks = dao.timeBlocksOnce(epochDay)
        dao.deleteTemplates(isWeekend)
        dao.upsertTemplates(
            blocks.mapIndexed { index, block ->
                TimeBlockTemplateEntity(
                    id = 0,
                    isWeekend = isWeekend,
                    startTime = block.startTime,
                    endTime = block.endTime,
                    title = block.title,
                    colorTag = block.colorTag,
                    sortOrder = index,
                )
            },
        )
    }

    suspend fun saveTemplateRows(isWeekend: Boolean, templates: List<TimeBlockTemplateEntity>) {
        dao.deleteTemplates(isWeekend)
        dao.upsertTemplates(templates.mapIndexed { index, row -> row.copy(id = 0, isWeekend = isWeekend, sortOrder = index) })
    }

    suspend fun saveTimeBlock(block: DailyTimeBlockEntity) = dao.upsertTimeBlock(block)
    suspend fun deleteTimeBlock(block: DailyTimeBlockEntity) = dao.deleteTimeBlock(block)
    suspend fun toggleTimeBlock(block: DailyTimeBlockEntity) = dao.upsertTimeBlock(block.copy(isCompleted = !block.isCompleted))

    /** PLAN-01: drop a block at [toIndex]; every block on that day gets a clean, stable order. */
    suspend fun moveTimeBlock(block: DailyTimeBlockEntity, toIndex: Int, epochDay: Long) {
        val blocks = dao.timeBlocksOnce(epochDay).sortedBy { it.sortOrder }.toMutableList()
        val from = blocks.indexOfFirst { it.id == block.id }
        if (from < 0) return
        val moved = blocks.removeAt(from)
        blocks.add(toIndex.coerceIn(0, blocks.size), moved)
        blocks.forEachIndexed { index, item ->
            if (item.sortOrder != index) dao.upsertTimeBlock(item.copy(sortOrder = index))
        }
    }

    // Tasks
    suspend fun setTop3Task(epochDay: Long, slot: String, title: String) {
        require(slot in TaskSlot.TOP3)
        val existing = dao.taskForSlot(epochDay, slot)
        if (title.isBlank() && existing != null) {
            dao.deleteTask(existing)
            return
        }
        if (title.isBlank()) return
        dao.upsertTask(
            (existing ?: DailyTaskEntity(
                epochDay = epochDay,
                slotType = slot,
                sortOrder = TaskSlot.TOP3.indexOf(slot),
            )).copy(title = title.trim()),
        )
    }

    suspend fun toggleTask(task: DailyTaskEntity) = dao.upsertTask(task.copy(isCompleted = !task.isCompleted))
    suspend fun saveTask(task: DailyTaskEntity) = dao.upsertTask(task)
    suspend fun deleteTask(task: DailyTaskEntity) = dao.deleteTask(task)

    suspend fun addOtherTask(epochDay: Long, title: String) {
        if (title.isBlank()) return
        val next = (dao.tasksOnce(epochDay).maxOfOrNull { it.sortOrder } ?: -1) + 1
        dao.upsertTask(
            DailyTaskEntity(
                epochDay = epochDay,
                slotType = TaskSlot.OTHER,
                title = title.trim(),
                sortOrder = next,
            ),
        )
    }

    suspend fun rolloverTasksFromYesterday(epochDay: Long): Int {
        val yesterday = DateLedger.fromEpochDay(epochDay).minusDays(1).toEpochDay()
        val existing = dao.tasksOnce(epochDay).filter { it.slotType == TaskSlot.OTHER }
        val existingTitles = existing.map { it.title.trim() }.toSet()
        val nextSort = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val rolled = dao.tasksOnce(yesterday)
            .filter { it.slotType == TaskSlot.OTHER && !it.isCompleted && it.title.isNotBlank() }
            .filterNot { it.title.trim() in existingTitles }
            .distinctBy { it.title.trim() }
            .mapIndexed { index, task ->
                task.copy(id = 0, epochDay = epochDay, sortOrder = nextSort + index, isCompleted = false)
            }
        if (rolled.isNotEmpty()) dao.upsertTasks(rolled)
        return rolled.size
    }

    // Daily notes / check-ins
    private suspend fun noteOrNew(epochDay: Long): DailyNoteEntity =
        dao.noteOnce(epochDay) ?: DailyNoteEntity(epochDay = epochDay)

    suspend fun setNoteText(epochDay: Long, text: String) =
        dao.upsertNote(noteOrNew(epochDay).copy(notesText = text))

    suspend fun setMood(epochDay: Long, score: Int?) =
        dao.upsertNote(noteOrNew(epochDay).copy(moodScore = score))

    suspend fun setSleepHours(epochDay: Long, hours: Double?) =
        dao.upsertNote(noteOrNew(epochDay).copy(sleepHours = hours))

    suspend fun setWaterGlasses(epochDay: Long, glasses: Int) {
        val clean = glasses.coerceIn(0, 99)
        dao.upsertNote(noteOrNew(epochDay).copy(waterGlasses = clean))
        val prefs = settings.current()
        if (prefs.autoMarkWaterHabit && clean >= prefs.waterGoal) {
            autoMarkWaterHabit(epochDay, clean)
        }
    }

    suspend fun incrementWater(epochDay: Long) {
        val current = noteOrNew(epochDay).waterGlasses
        setWaterGlasses(epochDay, current + 1)
    }

    suspend fun autoMarkWaterHabit(epochDay: Long, glasses: Int) {
        val habit = HabitStats.activeHabitsOn(dao.observeHabits().first(), epochDay)
            .firstOrNull { it.title.contains("water", ignoreCase = true) } ?: return
        val previous = dao.habitLogOnce(habit.id, epochDay)
        val value = previous?.shortValue?.takeIf { it.isNotBlank() } ?: glasses.toString()
        dao.upsertHabitLog(
            HabitLogEntity(
                habitId = habit.id,
                epochDay = epochDay,
                status = HabitStatus.DONE,
                shortValue = value,
            ),
        )
    }

    // Weekly review and goals
    suspend fun ensureWeeklyReview(isoYear: Int, isoWeek: Int) {
        if (dao.weeklyReviewOnce(isoYear, isoWeek) != null) return
        dao.upsertWeeklyReview(
            WeeklyReviewEntity(
                isoYear = isoYear,
                isoWeek = isoWeek,
                customMetricsJson = settings.current().defaultWeeklyCountersJson,
            ),
        )
    }

    suspend fun saveWeeklyReview(review: WeeklyReviewEntity) = dao.upsertWeeklyReview(review)

    /** Field-level writes prevent one debounced reflection field from clobbering another. */
    suspend fun updateWeeklyReviewText(isoYear: Int, isoWeek: Int, field: String, value: String) {
        ensureWeeklyReview(isoYear, isoWeek)
        val current = dao.weeklyReviewOnce(isoYear, isoWeek)
            ?: WeeklyReviewEntity(isoYear, isoWeek, customMetricsJson = settings.current().defaultWeeklyCountersJson)
        val updated = when (field) {
            Com.Evorez.executing.core.WeeklyReviewField.WORKED_WELL -> current.copy(workedWell = value)
            Com.Evorez.executing.core.WeeklyReviewField.CHALLENGES -> current.copy(challenges = value)
            Com.Evorez.executing.core.WeeklyReviewField.NEXT_WEEK_FOCUS -> current.copy(nextWeekFocus = value)
            else -> current
        }
        dao.upsertWeeklyReview(updated)
    }

    suspend fun updateWeeklyCounters(isoYear: Int, isoWeek: Int, counters: List<Com.Evorez.executing.core.WeeklyCounter>) {
        ensureWeeklyReview(isoYear, isoWeek)
        val current = dao.weeklyReviewOnce(isoYear, isoWeek)
            ?: WeeklyReviewEntity(isoYear, isoWeek, customMetricsJson = settings.current().defaultWeeklyCountersJson)
        dao.upsertWeeklyReview(current.copy(customMetricsJson = WeeklyMetrics.encode(counters)))
    }

    suspend fun saveCountersAsDefault(counters: List<Com.Evorez.executing.core.WeeklyCounter>) =
        settings.setDefaultWeeklyCountersJson(WeeklyMetrics.encode(counters))

    suspend fun addGoal(goal: GoalEntity) {
        dao.upsertGoal(goal.copy(sortOrder = dao.maxGoalSortOrder() + 1))
    }

    suspend fun saveGoal(goal: GoalEntity) = dao.upsertGoal(goal)
    suspend fun toggleGoal(goal: GoalEntity) = dao.upsertGoal(goal.copy(isCompleted = !goal.isCompleted))
    suspend fun deleteGoal(goal: GoalEntity) = dao.deleteGoal(goal)

    suspend fun reorderGoal(goal: GoalEntity, direction: Int) {
        val goals = dao.observeGoals().first()
        val index = goals.indexOfFirst { it.id == goal.id }
        val target = index + direction
        if (index < 0 || target !in goals.indices) return
        val other = goals[target]
        dao.updateGoalSortOrder(goal.id, other.sortOrder)
        dao.updateGoalSortOrder(other.id, goal.sortOrder)
    }

    // Onboarding / data ownership
    suspend fun seedFullDisciplineTemplate(today: LocalDate = LocalDate.now()) {
        if (dao.habitCount() == 0) {
            dao.upsertHabits(SeedTemplate.habits(today))
            dao.upsertTemplates(SeedTemplate.weekdayBlocks() + SeedTemplate.weekendBlocks())
            dao.upsertGoals(SeedTemplate.goals(YearMonth.from(today)))
            dao.upsertWeeklyReview(SeedTemplate.currentWeekReview(today))
            settings.setDefaultWeeklyCountersJson(WeeklyMetrics.DEFAULT_JSON)
        }
        settings.setOnboardingDone(true)
        // First-launch convenience: seed today's correct weekday/weekend plan without
        // touching any blocks the user has already created or edited.
        loadTemplateForDay(today.toEpochDay(), overwrite = false)
    }

    suspend fun startBlankLedger() {
        settings.setDefaultWeeklyCountersJson(WeeklyMetrics.EMPTY_JSON)
        settings.setOnboardingDone(true)
    }

    suspend fun resetAllData() {
        dao.deleteEverything()
        settings.restore(Com.Evorez.executing.core.SettingsSnapshot(onboardingDone = false))
    }

    suspend fun exportPayload(): BackupPayload = BackupPayload(
        exportedAtEpochMilli = System.currentTimeMillis(),
        settings = settings.current().toSnapshot(),
        habits = dao.allHabits(),
        habitLogs = dao.allHabitLogs(),
        timeBlockTemplates = dao.allTemplates(),
        dailyTimeBlocks = dao.allTimeBlocks(),
        dailyTasks = dao.allTasks(),
        dailyNotes = dao.allNotes(),
        weeklyReviews = dao.allWeeklyReviews(),
        goals = dao.allGoals(),
    )
}

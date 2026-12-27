package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitType

enum class OnboardingPriorityArea(
    val id: String,
    val title: String,
    val subtitle: String
) {
    HEALTH_FITNESS("health_fitness", "Health & Fitness", "Movement, hydration & vitality"),
    FOCUS_PRODUCTIVITY("focus_productivity", "Focus & Productivity", "Deep work & clear priorities"),
    STUDY_LEARNING("study_learning", "Study & Learning", "Reading, recall & skill building"),
    DISCIPLINE("discipline", "Discipline", "Daily follow-through & consistency"),
    SLEEP_RECOVERY("sleep_recovery", "Sleep & Recovery", "Wind-down routines & rest"),
    CAREER_GROWTH("career_growth", "Career & Growth", "Meaningful progress & output"),
    PERSONAL_DEVELOPMENT("personal_development", "Personal Development", "Reflection & intentional habits"),
    MENTAL_WELLBEING("mental_wellbeing", "Mental Wellbeing", "Calm resets & balance")
}

data class OnboardingPriorityToggleResult(
    val selectedIds: List<String>,
    val limitReached: Boolean
)

data class OnboardingStarterDraft(
    val id: String,
    val name: String,
    val category: String,
    val type: HabitType,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val durationMinutes: Int = 15,
    val iconKey: String = "bolt",
    val colorKey: String = "ACCENT",
    val priorityId: String = "",
    val isCustom: Boolean = false,
    val scheduleType: `in`.evorez.executing.domain.model.ScheduleType = `in`.evorez.executing.domain.model.ScheduleType.DAILY,
    val scheduleDaysMask: Int = 0b1111111,
    val frequencyTarget: Int = 1
)

data class OnboardingEditionSpec(
    val edition: AppEdition,
    val title: String,
    val description: String,
    val isUnlocked: Boolean
)

data class OnboardingSevenDayMilestone(
    val rank: DisciplineRank,
    val targetDays: Int,
    val title: String,
    val subtitle: String
)

/**
 * Pure deterministic offline onboarding engine for P1-B2:
 * - Max-3 priority selection
 * - Local personalized starter recommendations (max 3 selected by default)
 * - Edition catalog & entitlement check (never silently unlocks locked tiers)
 * - 7-day milestone preview grounded in DisciplineRank.INITIATE
 * - Deduplication of starter habits against existing DB habits and repeated taps
 */
object OnboardingEngine {

    const val TOTAL_PAGES = 4
    const val MAX_PRIORITY_SELECTIONS = 3
    const val MAX_DEFAULT_SELECTED_HABITS = 3

    fun togglePriority(
        currentSelectedIds: List<String>,
        priorityId: String
    ): OnboardingPriorityToggleResult {
        val validIds = OnboardingPriorityArea.entries.map { it.id }.toSet()
        if (priorityId !in validIds) {
            return OnboardingPriorityToggleResult(currentSelectedIds, limitReached = false)
        }
        return if (priorityId in currentSelectedIds) {
            OnboardingPriorityToggleResult(
                selectedIds = currentSelectedIds.filterNot { it == priorityId },
                limitReached = false
            )
        } else if (currentSelectedIds.size >= MAX_PRIORITY_SELECTIONS) {
            OnboardingPriorityToggleResult(
                selectedIds = currentSelectedIds,
                limitReached = true
            )
        } else {
            OnboardingPriorityToggleResult(
                selectedIds = currentSelectedIds + priorityId,
                limitReached = false
            )
        }
    }

    fun isEditionUnlocked(edition: AppEdition, entitlementState: EntitlementState): Boolean {
        return entitlementState.isEditionAccessible(edition)
    }

    fun editionCatalog(entitlementState: EntitlementState = EntitlementState()): List<OnboardingEditionSpec> {
        return listOf(
            OnboardingEditionSpec(
                edition = AppEdition.CLASSIC,
                title = "Classic",
                description = "Clean, timeless and organized.",
                isUnlocked = isEditionUnlocked(AppEdition.CLASSIC, entitlementState)
            ),
            OnboardingEditionSpec(
                edition = AppEdition.VERTEX,
                title = "Vertex",
                description = "Bold, structured and performance-focused.",
                isUnlocked = isEditionUnlocked(AppEdition.VERTEX, entitlementState)
            ),
            OnboardingEditionSpec(
                edition = AppEdition.NEON,
                title = "Neon",
                description = "Futuristic, energetic and expressive.",
                isUnlocked = isEditionUnlocked(AppEdition.NEON, entitlementState)
            ),
            OnboardingEditionSpec(
                edition = AppEdition.LUMINA,
                title = "Lumina",
                description = "Soft, luminous and elegant.",
                isUnlocked = isEditionUnlocked(AppEdition.LUMINA, entitlementState)
            ),
            OnboardingEditionSpec(
                edition = AppEdition.MOCHI,
                title = "Mochi",
                description = "Playful, tactile and friendly.",
                isUnlocked = isEditionUnlocked(AppEdition.MOCHI, entitlementState)
            ),
            OnboardingEditionSpec(
                edition = AppEdition.AURA,
                title = "Aura",
                description = "Calm, editorial and distraction-free.",
                isUnlocked = isEditionUnlocked(AppEdition.AURA, entitlementState)
            )
        )
    }

    fun recommendationsForPriorities(selectedPriorityIds: List<String>): List<OnboardingStarterDraft> {
        val poolByPriority = mapOf(
            OnboardingPriorityArea.HEALTH_FITNESS.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_walk_15",
                    name = "Walk for 15 minutes",
                    category = "Fitness",
                    type = HabitType.DURATION,
                    targetValue = 15.0,
                    unit = "min",
                    durationMinutes = 15,
                    iconKey = "fitness",
                    colorKey = "CORAL",
                    priorityId = OnboardingPriorityArea.HEALTH_FITNESS.id
                ),
                OnboardingStarterDraft(
                    id = "rec_water_glass",
                    name = "Drink a glass of water",
                    category = "Health",
                    type = HabitType.NUMERICAL,
                    targetValue = 1.0,
                    unit = "glass",
                    iconKey = "water",
                    colorKey = "SKY",
                    priorityId = OnboardingPriorityArea.HEALTH_FITNESS.id
                ),
                OnboardingStarterDraft(
                    id = "rec_stretch_5",
                    name = "Stretch for five minutes",
                    category = "Fitness",
                    type = HabitType.DURATION,
                    targetValue = 5.0,
                    unit = "min",
                    durationMinutes = 5,
                    iconKey = "fitness",
                    colorKey = "EMERALD",
                    priorityId = OnboardingPriorityArea.HEALTH_FITNESS.id
                )
            ),
            OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_plan_priorities",
                    name = "Plan today's priorities",
                    category = "Planning",
                    type = HabitType.BOOLEAN,
                    iconKey = "bolt",
                    colorKey = "VIOLET",
                    priorityId = OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id
                ),
                OnboardingStarterDraft(
                    id = "rec_focus_session",
                    name = "Complete one focused session",
                    category = "Focus",
                    type = HabitType.DURATION,
                    targetValue = 25.0,
                    unit = "min",
                    durationMinutes = 25,
                    iconKey = "focus",
                    colorKey = "AMBER",
                    priorityId = OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id
                ),
                OnboardingStarterDraft(
                    id = "rec_tomorrow_list",
                    name = "Prepare tomorrow's task list",
                    category = "Planning",
                    type = HabitType.BOOLEAN,
                    iconKey = "bolt",
                    colorKey = "INDIGO",
                    priorityId = OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id
                )
            ),
            OnboardingPriorityArea.STUDY_LEARNING.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_read_15",
                    name = "Read for 15 minutes",
                    category = "Study",
                    type = HabitType.DURATION,
                    targetValue = 15.0,
                    unit = "min",
                    durationMinutes = 15,
                    iconKey = "book",
                    colorKey = "AMBER",
                    priorityId = OnboardingPriorityArea.STUDY_LEARNING.id
                ),
                OnboardingStarterDraft(
                    id = "rec_study_session",
                    name = "Complete a focused study session",
                    category = "Study",
                    type = HabitType.DURATION,
                    targetValue = 25.0,
                    unit = "min",
                    durationMinutes = 25,
                    iconKey = "book",
                    colorKey = "VIOLET",
                    priorityId = OnboardingPriorityArea.STUDY_LEARNING.id
                ),
                OnboardingStarterDraft(
                    id = "rec_review_lessons",
                    name = "Review today's lessons",
                    category = "Study",
                    type = HabitType.BOOLEAN,
                    iconKey = "book",
                    colorKey = "SKY",
                    priorityId = OnboardingPriorityArea.STUDY_LEARNING.id
                )
            ),
            OnboardingPriorityArea.DISCIPLINE.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_meaningful_task",
                    name = "Complete one meaningful task",
                    category = "Discipline",
                    type = HabitType.BOOLEAN,
                    iconKey = "bolt",
                    colorKey = "EMERALD",
                    priorityId = OnboardingPriorityArea.DISCIPLINE.id
                ),
                OnboardingStarterDraft(
                    id = "rec_review_day",
                    name = "Review the day",
                    category = "Discipline",
                    type = HabitType.BOOLEAN,
                    iconKey = "journal",
                    colorKey = "INDIGO",
                    priorityId = OnboardingPriorityArea.DISCIPLINE.id
                ),
                OnboardingStarterDraft(
                    id = "rec_prepare_tomorrow",
                    name = "Prepare for tomorrow",
                    category = "Planning",
                    type = HabitType.BOOLEAN,
                    iconKey = "bolt",
                    colorKey = "AMBER",
                    priorityId = OnboardingPriorityArea.DISCIPLINE.id
                )
            ),
            OnboardingPriorityArea.SLEEP_RECOVERY.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_bedtime_routine",
                    name = "Follow a bedtime routine",
                    category = "Health",
                    type = HabitType.BOOLEAN,
                    iconKey = "sleep",
                    colorKey = "INDIGO",
                    priorityId = OnboardingPriorityArea.SLEEP_RECOVERY.id
                ),
                OnboardingStarterDraft(
                    id = "rec_unwind_10",
                    name = "Spend ten minutes unwinding",
                    category = "Mindfulness",
                    type = HabitType.DURATION,
                    targetValue = 10.0,
                    unit = "min",
                    durationMinutes = 10,
                    iconKey = "sleep",
                    colorKey = "VIOLET",
                    priorityId = OnboardingPriorityArea.SLEEP_RECOVERY.id
                )
            ),
            OnboardingPriorityArea.CAREER_GROWTH.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_high_impact_block",
                    name = "Advance one high-impact project",
                    category = "Focus",
                    type = HabitType.DURATION,
                    targetValue = 30.0,
                    unit = "min",
                    durationMinutes = 30,
                    iconKey = "code",
                    colorKey = "SKY",
                    priorityId = OnboardingPriorityArea.CAREER_GROWTH.id
                ),
                OnboardingStarterDraft(
                    id = "rec_skill_practice",
                    name = "Practice a core skill",
                    category = "Study",
                    type = HabitType.DURATION,
                    targetValue = 20.0,
                    unit = "min",
                    durationMinutes = 20,
                    iconKey = "book",
                    colorKey = "EMERALD",
                    priorityId = OnboardingPriorityArea.CAREER_GROWTH.id
                )
            ),
            OnboardingPriorityArea.PERSONAL_DEVELOPMENT.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_journal_reflection",
                    name = "Write a brief daily reflection",
                    category = "Mindfulness",
                    type = HabitType.BOOLEAN,
                    iconKey = "journal",
                    colorKey = "VIOLET",
                    priorityId = OnboardingPriorityArea.PERSONAL_DEVELOPMENT.id
                ),
                OnboardingStarterDraft(
                    id = "rec_read_10",
                    name = "Read 10 pages",
                    category = "Study",
                    type = HabitType.NUMERICAL,
                    targetValue = 10.0,
                    unit = "pages",
                    iconKey = "book",
                    colorKey = "AMBER",
                    priorityId = OnboardingPriorityArea.PERSONAL_DEVELOPMENT.id
                )
            ),
            OnboardingPriorityArea.MENTAL_WELLBEING.id to listOf(
                OnboardingStarterDraft(
                    id = "rec_breathe_5",
                    name = "Take five mindful minutes",
                    category = "Mindfulness",
                    type = HabitType.DURATION,
                    targetValue = 5.0,
                    unit = "min",
                    durationMinutes = 5,
                    iconKey = "medit",
                    colorKey = "EMERALD",
                    priorityId = OnboardingPriorityArea.MENTAL_WELLBEING.id
                ),
                OnboardingStarterDraft(
                    id = "rec_gratitude_note",
                    name = "Note one thing that went well",
                    category = "Mindfulness",
                    type = HabitType.BOOLEAN,
                    iconKey = "journal",
                    colorKey = "SKY",
                    priorityId = OnboardingPriorityArea.MENTAL_WELLBEING.id
                )
            )
        )

        val chosen = selectedPriorityIds.distinct().take(MAX_PRIORITY_SELECTIONS)
        if (chosen.isEmpty()) {
            // No priority picked yet: one starter per core area, second entry for health when present.
            // Missing pools are skipped instead of crashing the first onboarding render.
            val fallbackOrder = listOf(
                OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id,
                OnboardingPriorityArea.HEALTH_FITNESS.id,
                OnboardingPriorityArea.STUDY_LEARNING.id,
                OnboardingPriorityArea.DISCIPLINE.id,
                OnboardingPriorityArea.SLEEP_RECOVERY.id
            )
            val fallback = fallbackOrder.mapIndexedNotNull { index, id ->
                val pool = poolByPriority[id] ?: return@mapIndexedNotNull null
                if (index == 1) pool.getOrNull(1) ?: pool.firstOrNull() else pool.firstOrNull()
            }.distinctBy { it.id }
            if (fallback.isNotEmpty()) return fallback
        }

        // Round-robin across selected priorities so recommendations represent every selected area up front
        val buckets = chosen.mapNotNull { poolByPriority[it] }
        val result = mutableListOf<OnboardingStarterDraft>()
        val maxLen = buckets.maxOfOrNull { it.size } ?: 0
        for (idx in 0 until maxLen) {
            for (bucket in buckets) {
                if (idx < bucket.size) {
                    result += bucket[idx]
                }
            }
        }
        return result.distinctBy { it.name.lowercase() }.take(6)
    }

    fun defaultSelectedIds(recommendations: List<OnboardingStarterDraft>): List<String> {
        return recommendations.take(MAX_DEFAULT_SELECTED_HABITS).map { it.id }
    }

    fun adjustDraftTarget(draft: OnboardingStarterDraft, delta: Int): OnboardingStarterDraft {
        return when (draft.type) {
            HabitType.DURATION -> {
                val nextMin = (draft.durationMinutes + delta * 5).coerceIn(5, 180)
                draft.copy(durationMinutes = nextMin, targetValue = nextMin.toDouble(), unit = "min")
            }
            HabitType.NUMERICAL -> {
                val nextVal = (draft.targetValue.toInt() + delta).coerceIn(1, 50)
                draft.copy(targetValue = nextVal.toDouble())
            }
            HabitType.BOOLEAN, HabitType.AVOIDANCE -> draft
        }
    }

    fun sevenDayMilestonePreview(): OnboardingSevenDayMilestone {
        val rank = DisciplineRank.INITIATE
        return OnboardingSevenDayMilestone(
            rank = rank,
            targetDays = rank.requiredDays,
            title = "7-Day Milestone · ${rank.title.lowercase().replaceFirstChar { it.uppercase() }}",
            subtitle = "${rank.subtitle} · ${rank.badgeTitle}"
        )
    }

    fun deduplicateHabitsForInsert(
        candidates: List<HabitEntity>,
        existingHabits: List<HabitEntity>
    ): List<HabitEntity> {
        val seenNames = existingHabits.asSequence()
            .map { it.name.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        val result = mutableListOf<HabitEntity>()
        for (habit in candidates) {
            val trimmed = habit.name.trim()
            if (trimmed.isEmpty()) continue
            val norm = trimmed.lowercase()
            if (seenNames.add(norm)) {
                result += habit.copy(name = trimmed)
            }
        }
        return result
    }

    fun encodeStarterDrafts(drafts: List<OnboardingStarterDraft>): String {
        return drafts.joinToString("\n") { d ->
            listOf(
                d.id,
                d.name.replace("\n", " ").replace("|", "/"),
                d.category.replace("|", "/"),
                d.type.name,
                d.targetValue.toString(),
                d.unit.replace("|", "/"),
                d.durationMinutes.toString(),
                d.iconKey,
                d.colorKey,
                d.priorityId,
                d.isCustom.toString(),
                d.scheduleType.name,
                d.scheduleDaysMask.toString(),
                d.frequencyTarget.toString()
            ).joinToString("|")
        }
    }

    fun starterDraftsForPersonaPack(packId: String): List<OnboardingStarterDraft> {
        if (packId == "custom") return emptyList()
        val pack = `in`.evorez.executing.data.templates.BuiltInTemplates.PERSONA_PACKS
            .firstOrNull { it.id == packId } ?: return emptyList()
        return pack.habits.mapIndexed { idx, item ->
            OnboardingStarterDraft(
                id = "pack_${pack.id}_$idx",
                name = item.name,
                category = item.category,
                type = item.type,
                targetValue = item.targetValue,
                unit = item.unit,
                durationMinutes = item.durationMinutes,
                iconKey = item.iconKey,
                colorKey = item.colorKey,
                priorityId = pack.id,
                scheduleType = item.scheduleType,
                scheduleDaysMask = item.scheduleDaysMask,
                frequencyTarget = item.frequencyTarget
            )
        }
    }

    fun decodeStarterDrafts(encoded: String): List<OnboardingStarterDraft> {
        if (encoded.isBlank()) return emptyList()
        return encoded.lineSequence().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 11) return@mapNotNull null
            val type = runCatching { HabitType.valueOf(parts[3]) }.getOrDefault(HabitType.BOOLEAN)
            val schedType = parts.getOrNull(11)?.let {
                runCatching { `in`.evorez.executing.domain.model.ScheduleType.valueOf(it) }.getOrNull()
            } ?: `in`.evorez.executing.domain.model.ScheduleType.DAILY
            OnboardingStarterDraft(
                id = parts[0],
                name = parts[1],
                category = parts[2],
                type = type,
                targetValue = parts[4].toDoubleOrNull() ?: 1.0,
                unit = parts[5],
                durationMinutes = parts[6].toIntOrNull() ?: 15,
                iconKey = parts[7],
                colorKey = parts[8],
                priorityId = parts[9],
                isCustom = parts[10].toBooleanStrictOrNull() ?: false,
                scheduleType = schedType,
                scheduleDaysMask = parts.getOrNull(12)?.toIntOrNull() ?: 0b1111111,
                frequencyTarget = parts.getOrNull(13)?.toIntOrNull() ?: 1
            )
        }.toList()
    }
}

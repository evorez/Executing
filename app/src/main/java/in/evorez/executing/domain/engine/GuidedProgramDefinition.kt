package `in`.evorez.executing.domain.engine

data class ProgramStageDefinition(
    val weekNumber: Int,
    val title: String,
    val focusTheme: String,
    val baseMinutes: Int,
    val dailyPrompts: List<String>,
    val stageDays: Int = 7
)

data class GuidedProgramDefinition(
    val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val defaultDurationDays: Int,
    val supportedDurations: List<Int>,
    val estimatedDailyMinutes: Int,
    val stages: List<ProgramStageDefinition>,
    val completionAchievementTitle: String,
    val stageLabelPrefix: String = "Week"
) {
    private data class StageResolution(
        val stage: ProgramStageDefinition,
        val dayInStage: Int
    )

    private fun resolveStage(dayIndex: Int): StageResolution {
        val safeDay = dayIndex.coerceAtLeast(1)
        var cursor = 0
        for (stage in stages) {
            val span = stage.stageDays.coerceAtLeast(1)
            if (safeDay <= cursor + span) {
                return StageResolution(stage, (safeDay - cursor).coerceAtLeast(1))
            }
            cursor += span
        }
        val last = stages.last()
        return StageResolution(last, ((safeDay - 1) % last.stageDays.coerceAtLeast(1)) + 1)
    }

    fun stageForDay(dayIndex: Int): ProgramStageDefinition = resolveStage(dayIndex).stage

    fun isRecoveryDay(dayIndex: Int): Boolean {
        if (dayIndex <= 0) return false
        val resolved = resolveStage(dayIndex)
        return if (resolved.stage.stageDays == 7) {
            dayIndex % 7 == 0
        } else {
            resolved.dayInStage == resolved.stage.stageDays
        }
    }

    fun activityForDay(dayIndex: Int, scalePercent: Int = 100): String {
        val resolved = resolveStage(dayIndex)
        val stage = resolved.stage
        if (isRecoveryDay(dayIndex)) {
            return "$stageLabelPrefix ${stage.weekNumber} Recovery & Review: consolidate progress, adjust pace, and write a brief reflection."
        }
        val promptIndex = (resolved.dayInStage - 1).coerceAtLeast(0)
        val prompt = stage.dailyPrompts[promptIndex % stage.dailyPrompts.size]
        val scaledMin = ((stage.baseMinutes * scalePercent.coerceIn(50, 150)) / 100).coerceAtLeast(5)
        return "$prompt (~$scaledMin min)"
    }
}

package `in`.evorez.executing.ui.screens.templates

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.domain.engine.GuidedProgramCatalog
import `in`.evorez.executing.domain.engine.GuidedProgramDefinition
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.ProgramCompletionBadges
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.screens.rewards.ProgramCompletionBadgeCanvas
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GuidedProgramsSection(
    activeHabits: List<HabitEntity>,
    enrollments: List<GuidedProgramEnrollmentEntity>,
    modifier: Modifier = Modifier,
    onStartProgram: (GuidedProgramDefinition, Int, String, List<Long>, Int) -> Unit,
    onUpdateEnrollment: (GuidedProgramEnrollmentEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = rememberCurrentLocalDate()
    val phase4Actions = LocalPhase4Actions.current

    var inspectingProgram by remember { mutableStateOf<GuidedProgramDefinition?>(null) }
    var managingEnrollment by remember { mutableStateOf<GuidedProgramEnrollmentEntity?>(null) }

    val activeOrPaused = remember(enrollments) {
        enrollments.filter { it.status == GuidedProgramEngine.STATUS_ACTIVE || it.status == GuidedProgramEngine.STATUS_PAUSED }
    }
    val historyEnrollments = remember(enrollments) {
        enrollments.filter { it.status == GuidedProgramEngine.STATUS_COMPLETED || it.status == GuidedProgramEngine.STATUS_LEFT }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeOrPaused.isNotEmpty()) {
            SectionHeader("Active Programs")
            activeOrPaused.forEach { enrollment ->
                val def = GuidedProgramCatalog.byId(enrollment.programId) ?: return@forEach
                val summary = GuidedProgramEngine.summarize(enrollment, today)
                val stage = def.stageForDay(summary.currentDayIndex)
                val todayActivity = def.activityForDay(summary.currentDayIndex, enrollment.dailyTargetScalePercent)
                val completedSet = GuidedProgramEngine.parseIntCsv(enrollment.completedDaysCsv)
                val recoverySet = GuidedProgramEngine.parseIntCsv(enrollment.recoveryDaysCsv)
                val todayDone = summary.currentDayIndex in completedSet || summary.currentDayIndex in recoverySet

                ExecutingCard(
                    onClick = { managingEnrollment = enrollment },
                    elevated = true,
                    accentBorder = enrollment.status == GuidedProgramEngine.STATUS_ACTIVE
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = def.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = when {
                                enrollment.status == GuidedProgramEngine.STATUS_PAUSED ->
                                    "Paused · Day ${summary.currentDayIndex}/${summary.durationDays}"
                                summary.daysUntilStart == 1 ->
                                    "Starts tomorrow · ${summary.durationDays}d"
                                summary.daysUntilStart > 1 ->
                                    "Starts in ${summary.daysUntilStart}d · ${summary.durationDays}d"
                                else ->
                                    "Day ${summary.currentDayIndex}/${summary.durationDays}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${def.stageLabelPrefix} ${stage.weekNumber}: ${stage.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { summary.progressFraction },
                        color = colors.accent,
                        trackColor = colors.surfaceRecessed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.pill))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = todayActivity,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExecutingPillChip(
                            label = if (todayDone) "Checked In ✓" else "Check In Today",
                            selected = todayDone,
                            onClick = {
                                if (!todayDone) {
                                    onUpdateEnrollment(
                                        GuidedProgramEngine.markDayCompleted(enrollment, summary.currentDayIndex, today)
                                    )
                                }
                            }
                        )
                        val linkedHabit = GuidedProgramEngine.parseLongCsv(enrollment.linkedHabitIdsCsv)
                            .firstNotNullOfOrNull { lid -> activeHabits.firstOrNull { it.id == lid } }
                        ExecutingPillChip(
                            label = "Focus",
                            selected = false,
                            onClick = {
                                val scaledMin = ((stage.baseMinutes * enrollment.dailyTargetScalePercent) / 100).coerceAtLeast(10)
                                if (linkedHabit != null) {
                                    phase4Actions?.launchFocusForHabit?.invoke(linkedHabit, scaledMin.toDouble())
                                } else {
                                    phase4Actions?.openCreateHabitFromTemplate?.invoke("${def.title} Focus (${scaledMin}m)")
                                }
                            }
                        )
                        ExecutingPillChip(
                            label = "Skip",
                            selected = false,
                            onClick = {
                                onUpdateEnrollment(
                                    GuidedProgramEngine.markDaySkipped(enrollment, summary.currentDayIndex)
                                )
                            }
                        )
                        ExecutingPillChip(
                            label = "Manage",
                            selected = false,
                            onClick = { managingEnrollment = enrollment }
                        )
                    }
                }
            }
        }

        SectionHeader("Guided Programs")
        GuidedProgramCatalog.ALL_PROGRAMS.forEach { program ->
            ExecutingCard(
                onClick = { inspectingProgram = program },
                elevated = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = program.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${program.supportedDurations.joinToString("/")}d · ~${program.estimatedDailyMinutes}m/day",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = program.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        if (historyEnrollments.isNotEmpty()) {
            SectionHeader("Program History")
            historyEnrollments.take(10).forEach { hist ->
                val def = GuidedProgramCatalog.byId(hist.programId)
                val summary = GuidedProgramEngine.summarize(hist, today)
                val badgeSpec = ProgramCompletionBadges.badgeForProgram(hist.programId)
                ExecutingCard(recessed = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hist.status == GuidedProgramEngine.STATUS_COMPLETED) {
                            ProgramCompletionBadgeCanvas(
                                spec = badgeSpec,
                                unlocked = true,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = def?.title ?: hist.programId,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (hist.status == GuidedProgramEngine.STATUS_COMPLETED) {
                                        "Completed ✓"
                                    } else {
                                        "Left (${summary.completedDaysCount + summary.recoveryDaysCount}/${summary.durationDays}d preserved)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hist.status == GuidedProgramEngine.STATUS_COMPLETED) colors.accent else colors.textTertiary
                                )
                            }
                            if (hist.status == GuidedProgramEngine.STATUS_COMPLETED) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Badge Earned: ${badgeSpec.title} · ${summary.completedDaysCount} mission days + ${summary.recoveryDaysCount} recovery",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (inspectingProgram != null) {
        val program = inspectingProgram!!
        var selectedDuration by remember(program.id) { mutableIntStateOf(program.defaultDurationDays) }
        var scalePercent by remember(program.id) { mutableIntStateOf(100) }
        var startToday by remember(program.id) { mutableStateOf(true) }
        val linkedIds = remember(program.id) { mutableStateListOf<Long>() }

        ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
            onDismissRequest = { inspectingProgram = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(program.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text(program.summary, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                if (program.supportedDurations.size > 1) {
                    Text(stringResource(R.string.ui_duration), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        program.supportedDurations.forEach { d ->
                            ExecutingPillChip(
                                label = "$d Days",
                                selected = selectedDuration == d,
                                onClick = { selectedDuration = d }
                            )
                        }
                    }
                }

                Text(stringResource(R.string.ui_start_date), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExecutingPillChip("Today ($today)", startToday, { startToday = true })
                    ExecutingPillChip("Tomorrow (${today.plusDays(1)})", !startToday, { startToday = false })
                }

                Text(stringResource(R.string.ui_daily_target_intensity), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(75, 100, 125).forEach { pct ->
                        ExecutingPillChip("$pct%", scalePercent == pct, { scalePercent = pct })
                    }
                }

                Text("${program.stageLabelPrefix.uppercase()} STAGES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                val visibleStages = if (program.stages.any { it.stageDays != 7 } || selectedDuration != 30) {
                    program.stages
                } else {
                    program.stages.take(5)
                }
                visibleStages.forEach { st ->
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        color = colors.surfaceRecessed,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${program.stageLabelPrefix} ${st.weekNumber}: ${st.title} (${st.stageDays}d)", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Text(st.focusTheme, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }

                if (activeHabits.isNotEmpty()) {
                    Text(stringResource(R.string.ui_link_existing_habits_no_duplication), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    activeHabits.take(6).forEach { h ->
                        val checked = h.id in linkedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { c ->
                                    if (c) linkedIds.add(h.id) else linkedIds.remove(h.id)
                                }
                            )
                            Text(h.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }

                Button(
                    onClick = {
                        val startIso = if (startToday) today.toString() else today.plusDays(1).toString()
                        onStartProgram(program, selectedDuration, startIso, linkedIds.toList(), scalePercent)
                        inspectingProgram = null
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Start ${selectedDuration}-Day Program", fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (managingEnrollment != null) {
        val currentLive = enrollments.firstOrNull { it.id == managingEnrollment!!.id } ?: managingEnrollment!!
        val def = GuidedProgramCatalog.byId(currentLive.programId)
        val summary = GuidedProgramEngine.summarize(currentLive, today)
        val weekNum = def?.stageForDay(summary.currentDayIndex)?.weekNumber ?: (((summary.currentDayIndex - 1) / 7) + 1)
        val stagePrefix = def?.stageLabelPrefix ?: "Week"
        val existingReflections = GuidedProgramEngine.decodeReflections(currentLive.weeklyReflectionsJson)
        var reflectionDraft by remember(currentLive.id, weekNum) {
            mutableStateOf(existingReflections[weekNum].orEmpty())
        }

        ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
            onDismissRequest = { managingEnrollment = null },
            containerColor = colors.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(def?.title ?: currentLive.programId, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text(
                    "Day ${summary.currentDayIndex} of ${summary.durationDays} · ${summary.completedDaysCount} done · ${summary.recoveryDaysCount} recovery · ${summary.skippedDaysCount} skipped",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                if (def != null) {
                    Text("${stagePrefix.uppercase()} TIMELINE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        var cursor = 0
                        def.stages.takeWhile { cursor < summary.durationDays }.forEach { st ->
                            val startD = cursor + 1
                            val endD = (cursor + st.stageDays).coerceAtMost(summary.durationDays)
                            cursor += st.stageDays
                            val activeStage = summary.currentDayIndex in startD..endD
                            ExecutingPillChip(
                                label = "$stagePrefix ${st.weekNumber} ($startD–$endD)",
                                selected = activeStage,
                                onClick = {}
                            )
                        }
                    }
                }

                Text(stringResource(R.string.ui_adjust_daily_target), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(50, 75, 100, 125, 150).forEach { pct ->
                        ExecutingPillChip("${pct}%", currentLive.dailyTargetScalePercent == pct, {
                            onUpdateEnrollment(currentLive.copy(dailyTargetScalePercent = pct, updatedAtMillis = System.currentTimeMillis()))
                        })
                    }
                }

                Text("${stagePrefix.uppercase()} $weekNum REFLECTION", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                OutlinedTextField(
                    value = reflectionDraft,
                    onValueChange = { reflectionDraft = it },
                    placeholder = { Text(stringResource(R.string.ui_what_helped_consistency_this_week)) },
                    colors = executingTextFieldColors(),
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        onUpdateEnrollment(GuidedProgramEngine.saveWeeklyReflection(currentLive, weekNum, reflectionDraft))
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.ui_save_reflection), color = colors.accent)
                }

                ExecutingHairlineDivider()

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val updated = if (currentLive.status == GuidedProgramEngine.STATUS_PAUSED) {
                                GuidedProgramEngine.resume(currentLive)
                            } else {
                                GuidedProgramEngine.pause(currentLive)
                            }
                            onUpdateEnrollment(updated)
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(if (currentLive.status == GuidedProgramEngine.STATUS_PAUSED) "Resume" else "Pause", color = colors.textPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateEnrollment(GuidedProgramEngine.restart(currentLive, today.toString()))
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(stringResource(R.string.ui_restart), color = colors.textPrimary)
                    }
                }
                TextButton(
                    onClick = {
                        onUpdateEnrollment(GuidedProgramEngine.leavePreserveHistory(currentLive))
                        managingEnrollment = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.ui_leave_program_history_preserved), color = colors.danger)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

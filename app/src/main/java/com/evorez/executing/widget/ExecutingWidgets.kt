package com.evorez.executing.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.evorez.executing.MainActivity
import com.evorez.executing.data.db.ExecutingDatabase
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.preferences.PreferencesRepository
import com.evorez.executing.data.repository.ExecutingRepository
import com.evorez.executing.domain.engine.AnalyticsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.model.HabitDayState
import java.time.LocalDate

private val WidgetBg = ColorProvider(Color(0xFF0E1014))
private val WidgetSurface = ColorProvider(Color(0xFF171A21))
private val WidgetTextPrimary = ColorProvider(Color(0xFFF3F5F8))
private val WidgetTextMuted = ColorProvider(Color(0xFF9EA5B3))
private val WidgetAccent = ColorProvider(Color(0xFFF34C55))
private val WidgetBrandRed = ColorProvider(Color(0xFFEF232C))
private val WidgetSuccess = ColorProvider(Color(0xFF42D6A0))

object WidgetRefresher {
    suspend fun refreshAll(context: Context) {
        runCatching {
            HabitChecklistWidget().updateAll(context)
            DailyProgressWidget().updateAll(context)
            TopPrioritiesWidget().updateAll(context)
            QuickFocusWidget().updateAll(context)
        }
    }
}

private val KEY_HABIT_ID = ActionParameters.Key<Long>("habit_id")

class ToggleHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[KEY_HABIT_ID] ?: return
        val db = ExecutingDatabase.getInstance(context)
        val habit = db.habitDao().getHabit(habitId) ?: return
        val repo = ExecutingRepository(db)
        repo.toggleHabitCompletion(habit, LocalDate.now().toString())
        WidgetRefresher.refreshAll(context)
    }
}

class HabitChecklistWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context).getSnapshot()
        val today = LocalDate.now()
        val todayIso = today.toString()
        val habits = db.habitDao().getActiveHabits()
            .filter { HabitScheduleEngine.isScheduledOn(it, today) }
        val logsByHabit = db.habitLogDao().getLogsForDate(todayIso).associateBy { it.habitId }

        provideContent {
            HabitChecklistContent(
                habits = habits.take(5),
                completedIds = logsByHabit.filterValues { it.state == HabitDayState.COMPLETED }.keys,
                hideDetails = prefs.hideSensitiveWidgets,
                context = context
            )
        }
    }
}

@Composable
private fun HabitChecklistContent(
    habits: List<HabitEntity>,
    completedIds: Set<Long>,
    hideDetails: Boolean,
    context: Context
) {
    val openIntent = Intent(context, MainActivity::class.java)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBg)
            .cornerRadius(20.dp)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "E",
                    style = TextStyle(color = WidgetTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "X",
                    style = TextStyle(color = WidgetBrandRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "ECUTING",
                    style = TextStyle(color = WidgetTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "${habits.count { it.id in completedIds }}/${habits.size}",
                style = TextStyle(color = WidgetTextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (habits.isEmpty()) {
            Text(
                text = "No habits scheduled today.",
                style = TextStyle(color = WidgetTextMuted, fontSize = 13.sp)
            )
        } else if (hideDetails) {
            Text(
                text = "${habits.count { it.id in completedIds }} of ${habits.size} habits completed today.",
                style = TextStyle(color = WidgetTextPrimary, fontSize = 13.sp)
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = "Tap to open workspace",
                style = TextStyle(color = WidgetTextMuted, fontSize = 11.sp),
                modifier = GlanceModifier.clickable(actionStartActivity(openIntent))
            )
        } else {
            habits.forEach { habit ->
                val done = habit.id in completedIds
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(WidgetSurface)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .clickable(actionRunCallback<ToggleHabitWidgetAction>(actionParametersOf(KEY_HABIT_ID to habit.id))),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (done) "●" else "○",
                        style = TextStyle(
                            color = if (done) WidgetSuccess else WidgetTextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = habit.name,
                        style = TextStyle(
                            color = if (done) WidgetTextMuted else WidgetTextPrimary,
                            fontSize = 13.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class HabitChecklistWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitChecklistWidget()
}

class DailyProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = ExecutingDatabase.getInstance(context)
        val today = LocalDate.now()
        val habits = db.habitDao().getActiveHabits()
        val logsTodayList = db.habitLogDao().getLogsForDate(today.toString())
        val todaySummary = AnalyticsCalculator.completionSummaryForRange(habits, logsTodayList, today, today, today)
        val completed = todaySummary.completedCount
        val scheduledCount = todaySummary.scheduledCount
        val pct = todaySummary.ratePercent
        val allLogs = db.habitLogDao().getAllLogs().groupBy { it.habitId }
        val topStreak = habits.maxOfOrNull {
            StreakCalculator.calculate(it, allLogs[it.id].orEmpty(), today).currentStreak
        } ?: 0

        val openIntent = Intent(context, MainActivity::class.java)
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetBg)
                    .cornerRadius(20.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY",
                    style = TextStyle(color = WidgetAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = pct?.let { "$it%" } ?: "—",
                    style = TextStyle(color = WidgetTextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = if (scheduledCount == 0) "No tasks today · ${topStreak}d streak" else "$completed/$scheduledCount tasks · ${topStreak}d streak",
                    style = TextStyle(color = WidgetTextMuted, fontSize = 12.sp)
                )
            }
        }
    }
}

class DailyProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyProgressWidget()
}

class TopPrioritiesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context).getSnapshot()
        val today = LocalDate.now()
        val todayIso = today.toString()
        val nowMinutes = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        val activeHabits = db.habitDao().getActiveHabits()
            .filter { HabitScheduleEngine.isScheduledOn(it, today) }
        val completedIds = db.habitLogDao().getLogsForDate(todayIso)
            .filter { it.state == HabitDayState.COMPLETED }
            .map { it.habitId }
            .toSet()
        val top3 = activeHabits.filter { it.isTopThree }.take(3)
        val nextTimed = activeHabits
            .filter {
                val s = it.startTimeMinutes ?: return@filter false
                it.id !in completedIds && (s + it.durationMinutes) >= nowMinutes
            }
            .minByOrNull { it.startTimeMinutes!! }
        val openIntent = Intent(context, MainActivity::class.java)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetBg)
                    .cornerRadius(20.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity(openIntent))
            ) {
                Text(
                    text = "TOP 3 PRIORITIES",
                    style = TextStyle(color = WidgetAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (prefs.hideSensitiveWidgets) {
                    Text(
                        text = "${top3.count { it.id in completedIds }}/${top3.size} priorities complete",
                        style = TextStyle(color = WidgetTextPrimary, fontSize = 13.sp)
                    )
                } else if (top3.isEmpty()) {
                    Text(
                        text = "No priorities starred for today.",
                        style = TextStyle(color = WidgetTextMuted, fontSize = 12.sp)
                    )
                } else {
                    top3.forEach { t ->
                        val isDone = t.id in completedIds
                        Text(
                            text = "${if (isDone) "✓" else "·"} ${t.name}",
                            style = TextStyle(
                                color = if (isDone) WidgetTextMuted else WidgetTextPrimary,
                                fontSize = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                if (nextTimed != null && nextTimed.startTimeMinutes != null && !prefs.hideSensitiveWidgets) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    val hh = nextTimed.startTimeMinutes / 60
                    val mm = nextTimed.startTimeMinutes % 60
                    Text(
                        text = "Next: %02d:%02d ${nextTimed.name}".format(hh, mm),
                        style = TextStyle(color = WidgetTextMuted, fontSize = 11.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class TopPrioritiesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TopPrioritiesWidget()
}

class QuickFocusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("navigate_to", "focus")
        }
        provideContent {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetBg)
                    .cornerRadius(20.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clickable(actionStartActivity(intent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "●",
                    style = TextStyle(color = WidgetAccent, fontSize = 16.sp)
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
                Column {
                    Text(
                        text = "Start Focus Mode",
                        style = TextStyle(color = WidgetTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Less intention. More execution.",
                        style = TextStyle(color = WidgetTextMuted, fontSize = 11.sp)
                    )
                }
            }
        }
    }
}

class QuickFocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickFocusWidget()
}

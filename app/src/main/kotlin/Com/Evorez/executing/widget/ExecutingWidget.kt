package Com.Evorez.executing.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.appwidget.provideContent
import androidx.compose.ui.graphics.Color
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.data.ExecutingDatabase
import java.time.LocalDate

/** WIDGET-01: a 2x1 Glance widget that shows today's habit check-ins from the local ledger. */
class ExecutingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExecutingWidget()
}

class ExecutingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = ExecutingDatabase.create(context).dao()
        val habits = dao.allHabits()
        val today = LocalDate.now().toEpochDay()
        val active = HabitStats.activeHabitsOn(habits, today)
        val done = active.count { habit ->
            dao.habitLogOnce(habit.id, today)?.status == HabitStatus.DONE
        }
        val percent = if (active.isEmpty()) 0 else (done * 100f / active.size).toInt()
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Text(
                    text = "TODAY",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFA0A0A8)),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "$done of ${active.size} done",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFF2F2F4)),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = "$percent% · tap to open the ledger",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFF4B4B)),
                        fontSize = 12.sp,
                    ),
                )
            }
        }
    }
}

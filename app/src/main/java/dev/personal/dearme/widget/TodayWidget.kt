package dev.personal.dearme.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.personal.dearme.MainActivity
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.graph
import dev.personal.dearme.ui.theme.HabitColors
import java.time.LocalDate

private data class WidgetItem(val id: Long, val name: String, val emoji: String, val color: Int, val done: Boolean, val progress: String)

class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.graph.repository
        val today = LocalDate.now()
        val logs = repo.logsForDay(today).associateBy { it.habitId }
        val items = repo.allHabits().filter { Schedule.isDue(it, today) && logs[it.id]?.skipped != true }
            .sortedBy { it.timeOfDay.ordinal }
            .map { h ->
                val log = logs[h.id]
                WidgetItem(h.id, h.name, h.emoji, h.colorIndex, Schedule.isCompleted(h, log),
                    if (h.goalCount > 1) "${log?.count ?: 0}/${h.goalCount}" else "")
            }
        provideContent { Content(items) }
    }

    @Composable
    private fun Content(items: List<WidgetItem>) {
        val done = items.count { it.done }
        Column(
            modifier = GlanceModifier.fillMaxSize().background(Color(0xFFFFFBF5)).cornerRadius(22.dp).padding(12.dp),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("TODAY", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ColorProvider(Color(0xFF6B6375))))
                Spacer(GlanceModifier.defaultWeight())
                Text("$done/${items.size}", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ColorProvider(Color(0xFF6B6375))))
            }
            Spacer(GlanceModifier.height(8.dp))
            if (items.isEmpty()) {
                Text("Nothing planned. Tap to add a habit ✨", style = TextStyle(color = ColorProvider(Color(0xFF6B6375))),
                    modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()))
            } else if (done == items.size) {
                Text("All done today! Keep going! 🎉", style = TextStyle(fontWeight = FontWeight.Bold, color = ColorProvider(Color(0xFF2E7D32))))
                Spacer(GlanceModifier.height(6.dp))
            }
            LazyColumn {
                items(items, itemId = { it.id }) { item ->
                    Column {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth()
                                .background(HabitColors[item.color % HabitColors.size].let { if (item.done) it.copy(alpha = 0.45f) else it })
                                .cornerRadius(12.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .clickable(actionRunCallback<ToggleHabitAction>(actionParametersOf(HabitKey to item.id))),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.emoji, style = TextStyle(fontSize = 16.sp))
                            Spacer(GlanceModifier.width(8.dp))
                            Text(
                                item.name,
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight(),
                                style = TextStyle(
                                    color = ColorProvider(Color.White), fontWeight = FontWeight.Medium, fontSize = 14.sp,
                                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                            )
                            if (item.progress.isNotEmpty()) {
                                Text(item.progress, style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp))
                                Spacer(GlanceModifier.width(6.dp))
                            }
                            Box(
                                modifier = GlanceModifier.size(22.dp).cornerRadius(11.dp)
                                    .background(if (item.done) Color.White else Color(0x55FFFFFF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.done) Text("✓", style = TextStyle(color = ColorProvider(Color(0xFF2E7D32)), fontWeight = FontWeight.Bold))
                            }
                        }
                        Spacer(GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }
}

val HabitKey = ActionParameters.Key<Long>("habitId")

class ToggleHabitAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[HabitKey] ?: return
        val repo = context.graph.repository
        val h = repo.getHabit(id) ?: return
        repo.toggleDone(h, LocalDate.now())
        TodayWidget().updateAll(context)
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

object WidgetUpdater {
    suspend fun update(context: Context) {
        runCatching { TodayWidget().updateAll(context) }
    }
}

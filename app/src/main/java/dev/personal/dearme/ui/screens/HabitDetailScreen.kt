package dev.personal.dearme.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.domain.DayState
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.domain.Streaks
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.Nav
import dev.personal.dearme.ui.components.BackTopBar
import dev.personal.dearme.ui.components.EmptyState
import dev.personal.dearme.ui.components.ProgressRing
import dev.personal.dearme.ui.components.StatTile
import dev.personal.dearme.ui.theme.habitColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HabitDetailScreen(vm: AppViewModel, nav: Nav, habitId: Long) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val allLogs by vm.logs.collectAsStateWithLifecycle()
    val habit = habits.firstOrNull { it.id == habitId }
    Scaffold(topBar = {
        BackTopBar("Habit streak", nav::back) {
            if (habit != null) IconButton(onClick = { nav.editor(habit.id) }) { Icon(Icons.Default.Edit, contentDescription = "Edit habit") }
        }
    }) { pad ->
        if (habit == null) {
            EmptyState("🔍", "Habit not found", "It may have been deleted.", Modifier.padding(pad))
            return@Scaffold
        }
        val logs = allLogs[habit.id].orEmpty()
        val today = LocalDate.now()
        val color = habitColor(habit.colorIndex)
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Text(habit.emoji, fontSize = 36.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(habit.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text("${Schedule.describe(habit)} • ${habit.timeOfDay.label}" + Schedule.goalText(habit).let { if (it.isEmpty()) "" else " • $it" },
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (habit.archived) Text("Archived", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
            val current = Streaks.current(habit, logs, today)
            val longest = Streaks.longest(habit, logs, today)
            val total = Streaks.total(habit, logs)
            val rate30 = Streaks.completionRate(habit, logs, maxOf(today.minusDays(29), LocalDate.ofEpochDay(habit.startDate)), today)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Current streak", "$current", Modifier.weight(1f).testTag("currentStreak"), "🔥")
                StatTile("Longest streak", "$longest", Modifier.weight(1f), "🏆")
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Total completed", "$total", Modifier.weight(1f).testTag("totalCompleted"), "✅")
                Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(rate30, Modifier.size(52.dp), color = color) {
                            Text("${(rate30 * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.size(10.dp))
                        Text("Last 30 days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            HabitCalendar(habit, logs, today, onToggle = { d -> vm.toggleDone(habit, d) })
            Text("Tap a past day to mark it done or undo it.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            if (habit.notes.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text("Notes", style = MaterialTheme.typography.titleMedium)
                Text(habit.notes)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun HabitCalendar(habit: Habit, logs: Map<Long, HabitLog>, today: LocalDate, onToggle: (LocalDate) -> Unit) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val ym = YearMonth.parse(month)
    val color = habitColor(habit.colorIndex)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = ym.minusMonths(1).toString() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month") }
                Text(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                IconButton(onClick = { month = ym.plusMonths(1).toString() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month") }
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val offset = ym.atDay(1).dayOfWeek.value - 1
            val cells = offset + ym.lengthOfMonth()
            val rows = (cells + 6) / 7
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val dayNum = r * 7 + c - offset + 1
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                            if (dayNum in 1..ym.lengthOfMonth()) {
                                val d = ym.atDay(dayNum)
                                val state = Streaks.dayState(habit, logs, d, today)
                                val skipped = logs[d.toEpochDay()]?.skipped == true
                                val dueDay = Schedule.isDueIgnoringArchive(habit, d)
                                Column(
                                    Modifier.clip(CircleShape)
                                        .clickable(enabled = !d.isAfter(today) && dueDay) { onToggle(d) }
                                        .semantics { contentDescription = "${d.dayOfMonth} ${state.name.lowercase()}" },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("$dayNum", style = MaterialTheme.typography.bodySmall,
                                        color = if (d == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                    Box(
                                        Modifier.size(18.dp).clip(CircleShape).background(
                                            when {
                                                state == DayState.DONE -> color
                                                state == DayState.MISSED -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                                                skipped -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                dueDay && !d.isAfter(today) -> MaterialTheme.colorScheme.outlineVariant
                                                else -> Color.Transparent
                                            },
                                        ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (state == DayState.DONE) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        else if (skipped) Text("–", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

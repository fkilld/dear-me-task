package dev.personal.dearme.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.domain.Streaks
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.Nav
import dev.personal.dearme.ui.components.BackTopBar
import dev.personal.dearme.ui.components.EmptyState
import dev.personal.dearme.ui.components.Pill
import dev.personal.dearme.ui.components.ProgressRing
import dev.personal.dearme.ui.components.StatTile
import dev.personal.dearme.ui.theme.Success
import dev.personal.dearme.ui.theme.habitColor
import java.time.LocalDate

data class Badge(val emoji: String, val title: String, val desc: String, val earned: Boolean)

object Achievements {
    fun compute(habits: List<Habit>, logs: Map<Long, Map<Long, HabitLog>>, journalCount: Int, focusCount: Int, today: LocalDate): List<Badge> {
        val longest = habits.maxOfOrNull { Streaks.longest(it, logs[it.id].orEmpty(), today) } ?: 0
        val total = habits.sumOf { Streaks.total(it, logs[it.id].orEmpty()) }
        val perfectDay = (0L..90L).any { back ->
            val d = today.minusDays(back)
            val due = habits.filter { Schedule.isDueIgnoringArchive(it, d) && logs[it.id]?.get(d.toEpochDay())?.skipped != true }
            due.isNotEmpty() && due.all { Schedule.isCompleted(it, logs[it.id]?.get(d.toEpochDay())) }
        }
        return listOf(
            Badge("🌱", "First step", "Complete a habit", total >= 1),
            Badge("🔥", "On a roll", "3-day streak", longest >= 3),
            Badge("⚡", "Week warrior", "7-day streak", longest >= 7),
            Badge("🧠", "Habit formed", "21-day streak", longest >= 21),
            Badge("🏆", "Unstoppable", "30-day streak", longest >= 30),
            Badge("💯", "Century", "100 check-ins", total >= 100),
            Badge("⭐", "Perfect day", "Finish everything in a day", perfectDay),
            Badge("🧩", "Routine builder", "Add a ready-made routine", habits.any { it.routineId != null }),
            Badge("📓", "Dear diary", "7 journal entries", journalCount >= 7),
            Badge("🍅", "Deep focus", "10 focus sessions", focusCount >= 10),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(vm: AppViewModel, nav: Nav) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val journal by vm.journal.collectAsStateWithLifecycle()
    val sessions by vm.focusSessions.collectAsStateWithLifecycle()
    var month by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val days = if (month) 30 else 7
    val from = today.minusDays(days - 1L)

    val perDay = (0 until days).map { i ->
        val d = from.plusDays(i.toLong())
        val due = habits.filter { Schedule.isDueIgnoringArchive(it, d) && logs[it.id]?.get(d.toEpochDay())?.skipped != true }
        val done = due.count { Schedule.isCompleted(it, logs[it.id]?.get(d.toEpochDay())) }
        Triple(d, done, due.size)
    }
    val totalDue = perDay.sumOf { it.third }
    val totalDone = perDay.sumOf { it.second }
    val rate = if (totalDue == 0) 0f else totalDone.toFloat() / totalDue

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).testTag("statsScreen")) {
        Text("Your progress", style = MaterialTheme.typography.headlineMedium)
        Text("Visualize your journey.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("This week", !month, { month = false })
            Pill("30 days", month, { month = true })
        }
        Spacer(Modifier.height(14.dp))
        if (habits.isEmpty()) {
            EmptyState("📈", "No data yet", "Complete a few habits and your charts will appear here.")
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(rate, Modifier.size(84.dp), stroke = 10.dp) {
                        Text("${(rate * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("$totalDone of $totalDue", style = MaterialTheme.typography.titleLarge)
                        Text("habits completed", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${perDay.count { it.third > 0 && it.second == it.third }} perfect days", color = Success, style = MaterialTheme.typography.titleSmall)
                    }
                }
                Spacer(Modifier.height(16.dp))
                BarChart(perDay.map { if (it.third == 0) 0f else it.second.toFloat() / it.third }, perDay.map { it.first }, month)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Check-ins", "${habits.sumOf { Streaks.total(it, logs[it.id].orEmpty()) }}", Modifier.weight(1f), "✅")
            StatTile("Journal", "${journal.size}", Modifier.weight(1f), "📓")
            StatTile("Focus", "${sessions.sumOf { it.minutes } / 60}h", Modifier.weight(1f), "🍅")
        }

        val moods = journal.filter { it.mood > 0 && it.epochDay >= today.minusDays(29).toEpochDay() }.sortedBy { it.epochDay }
        if (moods.size >= 2) {
            Spacer(Modifier.height(16.dp))
            Text("Mood trend (30 days)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(16.dp)) {
                    MoodLine(moods.map { it.epochDay - today.minusDays(29).toEpochDay() to it.mood })
                    Text("Average: ${Catalog.moodEmoji(moods.map { it.mood }.average().let { Math.round(it).toInt() })} " +
                        Catalog.moodLabel(Math.round(moods.map { it.mood }.average()).toInt()),
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        val active = habits.filter { !it.archived }
        if (active.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Streaks", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = nav::manage) { Text("Manage habits") }
            }
            active.map { it to Streaks.current(it, logs[it.id].orEmpty(), today) }.sortedByDescending { it.second }.forEach { (h, streak) ->
                Surface(
                    onClick = { nav.habit(h.id) }, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(habitColor(h.colorIndex).copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Text(h.emoji, fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(h.name, style = MaterialTheme.typography.titleSmall)
                            val r = Streaks.completionRate(h, logs[h.id].orEmpty(), maxOf(from, LocalDate.ofEpochDay(h.startDate)), today)
                            Text("${(r * 100).toInt()}% · best ${Streaks.longest(h, logs[h.id].orEmpty(), today)}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("🔥 $streak", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Achievements", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val badges = Achievements.compute(habits, logs, journal.size, sessions.size, today)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
            badges.forEach { b ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (b.earned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(b.emoji, fontSize = 28.sp, color = Color.Black.copy(alpha = if (b.earned) 1f else 0.25f))
                        Text(b.title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                        Text(b.desc, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BarChart(values: List<Float>, dates: List<LocalDate>, dense: Boolean) {
    val barColor = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        val n = values.size
        val gap = if (dense) 3f else 14f
        val w = (size.width - gap * (n - 1)) / n
        values.forEachIndexed { i, v ->
            val x = i * (w + gap)
            drawRoundRect(track, Offset(x, 0f), Size(w, size.height), CornerRadius(w / 2, w / 2))
            val h = size.height * v
            if (h > 0) drawRoundRect(barColor, Offset(x, size.height - h), Size(w, h), CornerRadius(w / 2, w / 2))
        }
    }
    if (!dense) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            dates.forEach { d ->
                Text(d.dayOfWeek.name.take(1), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MoodLine(points: List<Pair<Long, Int>>) {
    val c = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
        val path = Path()
        points.forEachIndexed { i, (x, m) ->
            val px = size.width * x / 29f
            val py = size.height - (m - 1) / 4f * size.height
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            drawCircle(c, 6f, Offset(px, py))
        }
        drawPath(path, c, style = Stroke(4f))
    }
}

@Composable
fun ManageHabitsScreen(vm: AppViewModel, nav: Nav) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    Scaffold(topBar = { BackTopBar("Manage habits", nav::back) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (habits.isEmpty()) EmptyState("🗂️", "No habits yet", "Add one from the Today tab.")
            val active = habits.filter { !it.archived }
            active.forEachIndexed { i, h ->
                ManageRow(h, canUp = i > 0, canDown = i < active.lastIndex,
                    onUp = { vm.reorder(active.map { it.id }.toMutableList().apply { add(i - 1, removeAt(i)) }) },
                    onDown = { vm.reorder(active.map { it.id }.toMutableList().apply { add(i + 1, removeAt(i)) }) },
                    onArchive = { vm.setArchived(h, it) }, onEdit = { nav.editor(h.id) })
            }
            val archived = habits.filter { it.archived }
            if (archived.isNotEmpty()) {
                Text("Archived", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
                archived.forEach { h -> ManageRow(h, false, false, {}, {}, { vm.setArchived(h, it) }, { nav.editor(h.id) }) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ManageRow(h: Habit, canUp: Boolean, canDown: Boolean, onUp: () -> Unit, onDown: () -> Unit, onArchive: (Boolean) -> Unit, onEdit: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(h.emoji, fontSize = 20.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, style = MaterialTheme.typography.titleSmall)
                Text(Schedule.describe(h) + " · " + h.timeOfDay.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!h.archived) {
                IconButton(onClick = onUp, enabled = canUp) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move ${h.name} up") }
                IconButton(onClick = onDown, enabled = canDown) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move ${h.name} down") }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit ${h.name}") }
            Switch(checked = !h.archived, onCheckedChange = { onArchive(!it) }, modifier = Modifier.padding(end = 8.dp))
        }
    }
}

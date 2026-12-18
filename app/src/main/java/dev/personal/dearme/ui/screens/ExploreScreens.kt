package dev.personal.dearme.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.personal.dearme.content.Article
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.content.Routine
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.Nav
import dev.personal.dearme.ui.components.BackTopBar
import dev.personal.dearme.ui.components.EmptyState
import dev.personal.dearme.ui.components.GradientCard
import dev.personal.dearme.ui.components.Pill
import dev.personal.dearme.ui.theme.Ink
import dev.personal.dearme.ui.theme.habitColor
import dev.personal.dearme.data.Habit

@Composable
fun ExploreScreen(vm: AppViewModel, nav: Nav) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    var cat by rememberSaveable { mutableStateOf("All") }
    val cats = listOf("All") + Catalog.routines.map { it.category }.distinct()
    val recommended = if (settings.goals.isEmpty()) emptyList() else Catalog.recommend(mapOf("goals" to settings.goals))
    val shown = Catalog.routines.filter { cat == "All" || it.category == cat }
    val added = habits.mapNotNull { it.routineId }.toSet()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("exploreGrid"),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                Text("Explore", style = MaterialTheme.typography.headlineMedium)
                Text("Ready-made routines and tips to build better days.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (recommended.isNotEmpty() && cat == "All") {
            item(span = { GridItemSpan(2) }) {
                Column {
                    Text("✨ Recommended for you", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recommended, key = { "rec_" + it.id }) { r ->
                            RoutineCard(r, r.id in added, Modifier.width(170.dp)) { nav.routine(r.id) }
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(2) }) {
            Column {
                Text("📖 Master building new habits", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(Catalog.articles, key = { it.id }) { a -> ArticleCard(a) { nav.article(a.id) } }
                }
            }
        }
        item(span = { GridItemSpan(2) }) {
            Column {
                Text("🗂️ Create a routine", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c -> Pill(c, c == cat, { cat = c }) }
                }
            }
        }
        items(shown, key = { it.id }) { r -> RoutineCard(r, r.id in added) { nav.routine(r.id) } }
        item(span = { GridItemSpan(2) }) {
            Surface(onClick = nav::quiz, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🧩", fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Find your perfect routine", style = MaterialTheme.typography.titleMedium)
                        Text("Take the 3-question quiz again", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun RoutineCard(r: Routine, added: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GradientCard(r.gradient, modifier.height(190.dp).testTag("routine_${r.id}"), onClick) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Text(r.emoji, fontSize = 44.sp)
            Spacer(Modifier.weight(1f))
            Text(r.title, style = MaterialTheme.typography.titleMedium, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (added) "✓ Added" else "${r.habits.size} habits • ${r.category}", style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun ArticleCard(a: Article, onClick: () -> Unit) {
    GradientCard(a.gradient, Modifier.width(150.dp).height(130.dp), onClick) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text(a.emoji, fontSize = 30.sp)
            Spacer(Modifier.weight(1f))
            Text(a.title, style = MaterialTheme.typography.titleSmall, color = Ink, maxLines = 2)
            Text("${a.minutes} min read", style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun RoutineDetailScreen(vm: AppViewModel, nav: Nav, id: String) {
    val r = Catalog.routines.firstOrNull { it.id == id }
    val habits by vm.habits.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Scaffold(topBar = { BackTopBar(r?.category ?: "Routine", nav::back) }) { pad ->
        if (r == null) { EmptyState("🔍", "Routine not found", "", Modifier.padding(pad)); return@Scaffold }
        val selected = remember(id) { mutableStateListOf<Int>().apply { addAll(r.habits.indices) } }
        val existingNames = habits.filter { !it.archived }.map { it.name.lowercase() }.toSet()
        Column(Modifier.padding(pad).fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                GradientCard(r.gradient, Modifier.fillMaxWidth().height(170.dp)) {
                    Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Text(r.emoji, fontSize = 54.sp)
                        Spacer(Modifier.weight(1f))
                        Text(r.title, style = MaterialTheme.typography.headlineSmall, color = Ink)
                        Text(r.tagline, color = Ink.copy(alpha = 0.75f))
                    }
                }
                Spacer(Modifier.height(14.dp))
                r.article.forEach { p -> Text(p, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 10.dp)) }
                Text("Habits in this routine", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                r.habits.forEachIndexed { i, idea ->
                    val h = Habit(name = idea.name, repeatType = idea.repeat, weekdays = idea.weekdays, timesPerWeek = idea.timesPerWeek, goalCount = idea.goal, goalUnit = idea.unit)
                    Surface(
                        shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                            .clickable { if (i in selected) selected.remove(i) else selected.add(i) },
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(habitColor(idea.color).copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                Text(idea.emoji, fontSize = 20.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(idea.name, style = MaterialTheme.typography.titleSmall)
                                val goal = Schedule.goalText(h)
                                Text(listOf(Schedule.describe(h), idea.time.label, goal).filter { it.isNotEmpty() }.joinToString(" • ") +
                                    if (idea.name.lowercase() in existingNames) " • already in your list" else "",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (idea.subtasks.isNotEmpty()) Text(idea.subtasks.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Checkbox(checked = i in selected, onCheckedChange = { if (it) selected.add(i) else selected.remove(i) })
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Button(
                onClick = {
                    vm.addRoutine(r, selected.sorted().map { r.habits[it] })
                    Toast.makeText(context, "Added ${selected.size} habits to your day", Toast.LENGTH_SHORT).show()
                    nav.backToToday()
                },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp).testTag("addRoutine"),
                shape = RoundedCornerShape(18.dp),
            ) { Text("Add ${selected.size} habit${if (selected.size == 1) "" else "s"} to my day", fontSize = 17.sp) }
        }
    }
}

@Composable
fun ArticleScreen(nav: Nav, id: String) {
    val a = Catalog.articles.firstOrNull { it.id == id }
    Scaffold(topBar = { BackTopBar("Tips", nav::back) }) { pad ->
        if (a == null) { EmptyState("🔍", "Not found", "", Modifier.padding(pad)); return@Scaffold }
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            GradientCard(a.gradient, Modifier.fillMaxWidth().height(150.dp)) {
                Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.BottomStart) {
                    Column {
                        Text(a.emoji, fontSize = 48.sp)
                        Text(a.title, style = MaterialTheme.typography.headlineSmall, color = Ink)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            a.body.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp)) }
            Button(onClick = nav::ideas, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Start a habit now") }
        }
    }
}

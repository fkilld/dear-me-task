package dev.personal.dearme.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.data.JournalEntry
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.Nav
import dev.personal.dearme.ui.components.BackTopBar
import dev.personal.dearme.ui.components.EmptyState
import dev.personal.dearme.ui.components.PillGroup
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun JournalScreen(vm: AppViewModel, nav: Nav) {
    val entries by vm.journal.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val todayEntry = entries.firstOrNull { it.epochDay == today.toEpochDay() }
    var month by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val ym = YearMonth.parse(month)
    val byDay = entries.associateBy { it.epochDay }

    LazyColumn(Modifier.fillMaxSize().testTag("journalList"), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Journal", style = MaterialTheme.typography.headlineMedium)
            Text("Reset your mind, reconnect with yourself.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Surface(
                onClick = { nav.journalEntry(today.toEpochDay(), 0) },
                shape = MaterialTheme.shapes.large, color = Color(0xFFFFF1C1), modifier = Modifier.fillMaxWidth().testTag("writeToday"),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (todayEntry != null) Catalog.moodEmoji(todayEntry.mood) else "✍️", fontSize = 34.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (todayEntry != null) "Today's entry" else "Write today's entry", style = MaterialTheme.typography.titleMedium, color = Color(0xFF2B2530))
                        Text(todayEntry?.text?.takeIf { it.isNotBlank() } ?: Catalog.promptFor(today.toEpochDay()),
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF2B2530).copy(alpha = 0.75f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            // Mood calendar
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { month = ym.minusMonths(1).toString() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month") }
                        Text("Mood calendar · " + ym.format(DateTimeFormatter.ofPattern("MMM yyyy")), style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        IconButton(onClick = { month = ym.plusMonths(1).toString() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month") }
                    }
                    val offset = ym.atDay(1).dayOfWeek.value - 1
                    val rows = (offset + ym.lengthOfMonth() + 6) / 7
                    for (r in 0 until rows) {
                        Row(Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val n = r * 7 + c - offset + 1
                                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                    if (n in 1..ym.lengthOfMonth()) {
                                        val d = ym.atDay(n)
                                        val e = byDay[d.toEpochDay()]
                                        Box(
                                            Modifier.fillMaxSize().clip(CircleShape)
                                                .background(if (e != null) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                                .clickable(enabled = !d.isAfter(today)) { nav.journalEntry(d.toEpochDay(), 0) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (e != null && e.mood > 0) Text(Catalog.moodEmoji(e.mood), fontSize = 18.sp)
                                            else Text("$n", style = MaterialTheme.typography.bodySmall,
                                                color = if (d.isAfter(today)) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val inMonth = entries.filter { YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) == ym && it.mood > 0 }
                    if (inMonth.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Catalog.moods.forEach { (v, p) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(p.second, fontSize = 20.sp)
                                    Text("${inMonth.count { it.mood == v }}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Past entries", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
        }
        if (entries.isEmpty()) item { EmptyState("📓", "No entries yet", "Write a few lines each evening — it only takes a minute.") }
        items(entries, key = { it.epochDay }) { e ->
            Surface(
                onClick = { nav.journalEntry(e.epochDay, 0) }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Catalog.moodEmoji(e.mood), fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(LocalDate.ofEpochDay(e.epochDay).format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), style = MaterialTheme.typography.titleSmall)
                        if (e.feelingList.isNotEmpty()) Text(e.feelingList.joinToString("  "), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (e.text.isNotBlank()) Text(e.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun JournalEntryScreen(vm: AppViewModel, nav: Nav, day: Long, presetMood: Int) {
    val entries by vm.journal.collectAsStateWithLifecycle()
    val existing = entries.firstOrNull { it.epochDay == day }
    var mood by rememberSaveable { mutableStateOf(presetMood) }
    var feelings by rememberSaveable { mutableStateOf(setOf<String>()) }
    var reasons by rememberSaveable { mutableStateOf(setOf<String>()) }
    var text by rememberSaveable { mutableStateOf("") }
    var gratitude by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(existing) {
        if (!loaded && existing != null) {
            loaded = true
            if (presetMood == 0) mood = existing.mood
            feelings = existing.feelingList.toSet(); reasons = existing.reasonList.toSet(); text = existing.text; gratitude = existing.gratitude
        }
    }
    val date = LocalDate.ofEpochDay(day)
    fun save() {
        vm.saveJournal(JournalEntry(day, mood, feelings.joinToString(","), reasons.joinToString(","), text.trim(), gratitude.trim()))
        nav.back()
    }

    Scaffold(
        topBar = {
            BackTopBar(date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")), nav::back) {
                if (existing != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete entry") }
            }
        },
        bottomBar = {
            Button(onClick = ::save, modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp).testTag("saveJournal"), shape = RoundedCornerShape(18.dp)) {
                Text("Save entry", fontSize = 17.sp)
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Today's mood", style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Catalog.moods.forEach { (v, p) ->
                    val sel = v == mood
                    Column(
                        Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { mood = v }.padding(8.dp)
                            .semantics { contentDescription = "Select mood ${p.first}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(p.second, fontSize = if (sel) 40.sp else 32.sp)
                        Text(p.first, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Today I'm feeling…", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            PillGroup(Catalog.feelings, feelings, { f -> feelings = if (f in feelings) feelings - f else feelings + f }, color = Color(0xFFFF8A3D))
            Spacer(Modifier.height(18.dp))
            Text("I feel this way because of…", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            PillGroup(Catalog.reasons, reasons, { r -> reasons = if (r in reasons) reasons - r else reasons + r }, color = Color(0xFF2BA4E8))
            Spacer(Modifier.height(18.dp))
            Text("Dear me…", style = MaterialTheme.typography.titleMedium)
            Text(Catalog.promptFor(day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp).testTag("journalText"),
                placeholder = { Text("Write anything that's on your mind…") }, shape = RoundedCornerShape(18.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text("🙏 Grateful for", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = gratitude, onValueChange = { gratitude = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("One good thing from today") }, shape = RoundedCornerShape(18.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this entry?") },
            confirmButton = { TextButton(onClick = { vm.deleteJournal(day); confirmDelete = false; nav.back() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

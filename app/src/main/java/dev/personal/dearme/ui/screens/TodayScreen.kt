package dev.personal.dearme.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.data.Subtask
import dev.personal.dearme.data.TimeOfDay
import dev.personal.dearme.domain.Reorder
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.domain.TodayRow
import dev.personal.dearme.domain.Streaks
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.Nav
import dev.personal.dearme.ui.components.Confetti
import dev.personal.dearme.ui.components.EmptyState
import dev.personal.dearme.ui.components.LinearBar
import dev.personal.dearme.ui.components.SectionHeader
import dev.personal.dearme.ui.theme.Success
import dev.personal.dearme.ui.theme.habitColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun TodayScreen(vm: AppViewModel, nav: Nav) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val subtasks by vm.subtasks.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val journal by vm.journal.collectAsStateWithLifecycle()
    var selectedDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val date = LocalDate.ofEpochDay(selectedDay)
    val today = LocalDate.now()
    val context = LocalContext.current

    val due = habits.filter { Schedule.isDue(it, date) }
    fun logOf(h: Habit) = logs[h.id]?.get(selectedDay)
    val counted = due.filter { logOf(it)?.skipped != true }
    val doneCount = counted.count { Schedule.isCompleted(it, logOf(it)) }
    val allDone = counted.isNotEmpty() && doneCount == counted.size

    var confettiKey by remember { mutableIntStateOf(0) }
    var lastDone by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(allDone, selectedDay) {
        if (lastDone == false && allDone && settings.celebrate) confettiKey++
        lastDone = allDone
    }
    var confirmDelete by remember { mutableStateOf<Habit?>(null) }

    // Drag and drop: long-press a habit and move it; dropping it under another section changes its time of day.
    val visible = due.filter { !settings.hideCompleted || !Schedule.isCompleted(it, logOf(it)) }
    val byId = visible.associateBy { it.id }
    val built = remember(visible.map { it.id to it.timeOfDay }) { Reorder.rowsFor(visible.map { it.id to it.timeOfDay }) }
    val listState = rememberLazyListState()
    val drag = remember(listState) { TodayDragState(listState).also { it.rows = built } }
    var pendingDrop by remember { mutableStateOf<List<TodayRow>?>(null) }
    LaunchedEffect(built, drag.draggingKey, pendingDrop) {
        if (drag.draggingKey != null) return@LaunchedEffect
        val pending = pendingDrop
        // After a drop, keep showing the new order until the database reports it (or give up after a moment).
        if (pending != null && pending != built) delay(1500)
        drag.rows = built
        pendingDrop = null
    }
    val density = LocalDensity.current
    LaunchedEffect(drag.draggingKey) {
        if (drag.draggingKey == null) return@LaunchedEffect
        val edge = with(density) { 72.dp.toPx() }
        val speed = with(density) { 14.dp.toPx() }
        while (drag.draggingKey != null) {
            drag.scrollAndSwap(drag.autoScrollSpeed(edge, speed))
            withFrameNanos { }
        }
    }
    fun drop(): Boolean {
        val moved = drag.finish()
        if (moved) {
            val (ids, sections) = Reorder.result(drag.rows)
            pendingDrop = drag.rows
            vm.applyTodayOrder(ids, sections)
        }
        return moved
    }
    val dragging = drag.draggingKey != null

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("todayList"),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
        ) {
            item {
                Header(settings.userName, date, today, onToday = { selectedDay = today.toEpochDay() }, onSettings = nav::settings,
                    hideCompleted = settings.hideCompleted, onToggleHide = { vm.updateSettings { it.copy(hideCompleted = !it.hideCompleted) } })
            }
            item {
                WeekStrip(date, settings.weekStartsSunday, habits, logs) { selectedDay = it.toEpochDay() }
            }
            item {
                ProgressCard(doneCount, counted.size, Catalog.quoteFor(selectedDay), allDone)
            }
            val entry = journal.firstOrNull { it.epochDay == selectedDay }
            if (!date.isAfter(today)) item {
                MoodCard(entry?.mood ?: 0) { mood -> nav.journalEntry(selectedDay, mood) }
            }
            if (due.isEmpty()) {
                item {
                    EmptyState(
                        "🌱", if (habits.isEmpty()) "Let's build your routine" else "Nothing planned for this day",
                        if (habits.isEmpty()) "Add your first habit or pick a ready-made routine to get started." else "Enjoy the free time, or add something new.",
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = nav::ideas) { Text("Add habit") }
                            TextButton(onClick = nav::explore) { Text("Browse routines") }
                        }
                    }
                }
            }
            val rows = drag.rows
            val sectionOf = buildMap {
                var current: TimeOfDay? = null
                rows.forEach { r -> if (r is TodayRow.Header) current = r.timeOfDay else current?.let { put((r as TodayRow.Item).habitId, it) } }
            }
            items(rows, key = { it.key }) { row ->
                when (row) {
                    is TodayRow.Header -> {
                        val members = rows.filterIsInstance<TodayRow.Item>().filter { sectionOf[it.habitId] == row.timeOfDay }.mapNotNull { byId[it.habitId] }
                        Box(Modifier.animateItem()) {
                            if (members.isNotEmpty() || dragging) {
                                SectionHeader("${row.timeOfDay.emoji}  ${row.timeOfDay.label}") {
                                    Text(
                                        if (members.isEmpty()) "Drop here" else "${members.count { Schedule.isCompleted(it, logOf(it)) }}/${members.size} completed",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    is TodayRow.Item -> {
                        val h = byId[row.habitId]
                        val lifted = drag.draggingKey == row.key
                        DisposableEffect(row.key) { onDispose { if (drag.draggingKey == row.key) drop() } }
                        Column(
                            if (lifted) Modifier.zIndex(1f).graphicsLayer { translationY = drag.translationOf(row.key); scaleX = 1.03f; scaleY = 1.03f }
                            else Modifier.animateItem(),
                        ) {
                            if (h != null) {
                                HabitCard(
                                    habit = h, log = logOf(h), subtasks = subtasks[h.id].orEmpty(), date = date,
                                    streak = Streaks.current(h, logs[h.id].orEmpty(), today),
                                    onCheck = {
                                        if (date.isAfter(today)) Toast.makeText(context, "You can't complete future days yet", Toast.LENGTH_SHORT).show()
                                        else if (h.goalCount > 1 && !Schedule.isCompleted(h, logOf(h))) vm.addProgress(h, date, 1)
                                        else vm.toggleDone(h, date)
                                    },
                                    onComplete = { if (!date.isAfter(today)) vm.toggleDone(h, date) },
                                    onPlus = { if (!date.isAfter(today)) vm.addProgress(h, date, 1) },
                                    onMinus = { vm.addProgress(h, date, -1) },
                                    onSubtask = { if (!date.isAfter(today)) vm.toggleSubtask(h, date, it) },
                                    onSkip = { vm.toggleSkip(h, date) },
                                    onEdit = { nav.editor(h.id) },
                                    onStats = { nav.habit(h.id) },
                                    onFocus = { nav.focusFor(h) },
                                    onDelete = { confirmDelete = h },
                                    lifted = lifted,
                                    onDragStart = { drag.start(row.key) },
                                    onDragBy = drag::dragBy,
                                    onDragEnd = ::drop,
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }
                }
            }
        }
        // Hidden while dragging so it doesn't cover the card being moved near the bottom.
        if (!dragging) ExtendedFloatingActionButton(
            onClick = nav::ideas,
            icon = { Icon(Icons.Default.Add, null) },
            text = { Text("Add habit") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("addHabitFab"),
        )
        Confetti(confettiKey)
    }

    confirmDelete?.let { h ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete \"${h.name}\"?") },
            text = { Text("This removes the habit and all its history. You can archive it instead to keep the history.") },
            confirmButton = { TextButton(onClick = { vm.deleteHabit(h); confirmDelete = null }) { Text("Delete") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { vm.setArchived(h, true); confirmDelete = null }) { Text("Archive") }
                    TextButton(onClick = { confirmDelete = null }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun Header(name: String, date: LocalDate, today: LocalDate, onToday: () -> Unit, onSettings: () -> Unit, hideCompleted: Boolean, onToggleHide: () -> Unit) {
    val hour = LocalTime.now().hour
    val greet = when (hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; in 17..21 -> "Good evening"; else -> "Hello" }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("$greet${if (name.isNotBlank()) ", $name" else ""} 👋", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                when (date) { today -> "Today"; today.minusDays(1) -> "Yesterday"; today.plusDays(1) -> "Tomorrow"; else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM")) },
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.testTag("dayTitle"),
            )
        }
        if (date != today) IconButton(onClick = onToday) { Icon(Icons.Default.Today, contentDescription = "Go to today") }
        IconButton(onClick = onToggleHide) {
            Icon(if (hideCompleted) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = if (hideCompleted) "Show completed" else "Hide completed")
        }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
    }
}

@Composable
fun WeekStrip(selected: LocalDate, sundayFirst: Boolean, habits: List<Habit>, logs: Map<Long, Map<Long, HabitLog>>, onSelect: (LocalDate) -> Unit) {
    val first = selected.with(TemporalAdjusters.previousOrSame(if (sundayFirst) DayOfWeek.SUNDAY else DayOfWeek.MONDAY))
    val today = LocalDate.now()
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSelect(selected.minusWeeks(1)) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            (0L..6L).forEach { i ->
                val d = first.plusDays(i)
                val dueH = habits.filter { Schedule.isDue(it, d) && logs[it.id]?.get(d.toEpochDay())?.skipped != true }
                val done = dueH.count { Schedule.isCompleted(it, logs[it.id]?.get(d.toEpochDay())) }
                val complete = dueH.isNotEmpty() && done == dueH.size && !d.isAfter(today)
                val isSel = d == selected
                Column(
                    Modifier.clip(RoundedCornerShape(14.dp))
                        .background(if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onSelect(d) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .semantics { contentDescription = "Day ${d.dayOfMonth}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .background(
                                when {
                                    complete -> Success
                                    done > 0 && !d.isAfter(today) -> Success.copy(alpha = 0.25f)
                                    else -> Color.Transparent
                                },
                            )
                            .then(if (d == today && !complete) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (complete) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        else Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleSmall, fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium)
                    }
                }
            }
        }
        IconButton(onClick = { onSelect(selected.plusWeeks(1)) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
        }
    }
}

@Composable
private fun ProgressCard(done: Int, total: Int, quote: String, allDone: Boolean) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (allDone) "All done! 🎉" else if (total == 0) "A fresh page ✨" else "$done of $total completed",
                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).testTag("progressText"),
                )
                if (total > 0) Text("${(done * 100 / total)}%", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(10.dp))
            LinearBar(if (total == 0) 0f else done.toFloat() / total, MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(10.dp))
            Text("“$quote”", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun MoodCard(mood: Int, onMood: (Int) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(if (mood == 0) "How are you feeling?" else "Today's mood: ${Catalog.moodLabel(mood)}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Catalog.moods.forEach { (value, pair) ->
                    val sel = value == mood
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onMood(value) }.padding(6.dp)
                            .semantics { contentDescription = "Mood ${pair.first}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(pair.second, fontSize = if (sel) 32.sp else 26.sp)
                        Text(pair.first, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitCard(
    habit: Habit, log: HabitLog?, subtasks: List<Subtask>, date: LocalDate, streak: Int,
    onCheck: () -> Unit, onComplete: () -> Unit, onPlus: () -> Unit, onMinus: () -> Unit, onSubtask: (Long) -> Unit,
    onSkip: () -> Unit, onEdit: () -> Unit, onStats: () -> Unit, onFocus: () -> Unit, onDelete: () -> Unit,
    lifted: Boolean = false,
    /** When set, long-pressing the card picks it up to drag; releasing without moving opens the menu instead. */
    onDragStart: (() -> Unit)? = null,
    onDragBy: (Float) -> Unit = {},
    /** Called on release; returns whether the card was moved. */
    onDragEnd: () -> Boolean = { false },
) {
    val done = Schedule.isCompleted(habit, log)
    val skipped = log?.skipped == true
    val color = habitColor(habit.colorIndex)
    val bg by animateColorAsState(if (done) color else MaterialTheme.colorScheme.surface, label = "cardBg")
    val fg = if (done) Color.White else MaterialTheme.colorScheme.onSurface
    var expanded by rememberSaveable(habit.id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val dragStart by rememberUpdatedState(onDragStart)
    val dragBy by rememberUpdatedState(onDragBy)
    val dragEnd by rememberUpdatedState(onDragEnd)
    val gestures = if (onDragStart == null) {
        Modifier.combinedClickable(onClick = { expanded = !expanded }, onLongClick = { menu = true })
    } else {
        // The click handler sits outside the drag detector, so a long press that ends in a drag or the menu is not also a tap.
        Modifier.clickable { expanded = !expanded }.pointerInput(habit.id) {
            detectDragGesturesAfterLongPress(
                onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); dragStart?.invoke() },
                onDrag = { change, amount -> change.consume(); dragBy(amount.y) },
                onDragEnd = { if (!dragEnd()) menu = true },
                onDragCancel = { dragEnd() },
            )
        }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = if (done) null else BorderStroke(1.5.dp, color.copy(alpha = 0.35f)),
        shadowElevation = if (lifted) 10.dp else if (done) 3.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
            .then(gestures)
            .testTag("habit_${habit.name}")
            .then(if (skipped) Modifier.background(Color.Transparent) else Modifier),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (done) Color.White.copy(alpha = 0.25f) else color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) { Text(habit.emoji, fontSize = 22.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        habit.name, style = MaterialTheme.typography.titleMedium, color = fg.copy(alpha = if (skipped) 0.5f else 1f),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        textDecoration = if (skipped) TextDecoration.LineThrough else null,
                    )
                    val parts = buildList {
                        add(if (habit.isTask) "To-do" else Schedule.describe(habit))
                        if (habit.goalCount > 1 || habit.goalUnit != "times") add("${log?.count ?: 0}/${habit.goalCount} ${habit.goalUnit}")
                        if (subtasks.isNotEmpty()) add("${log?.doneSubtaskIds?.count { id -> subtasks.any { it.id == id } } ?: 0}/${subtasks.size} steps")
                        if (streak > 1) add("🔥 $streak")
                        if (skipped) add("Skipped")
                    }
                    Text(parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.75f))
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More options for ${habit.name}", tint = fg.copy(alpha = 0.7f)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(if (skipped) "Unskip" else "Skip today") }, leadingIcon = { Icon(Icons.Default.SkipNext, null) }, onClick = { menu = false; onSkip() })
                        DropdownMenuItem(text = { Text("Edit") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menu = false; onEdit() })
                        DropdownMenuItem(text = { Text("Progress & streak") }, leadingIcon = { Icon(Icons.Default.BarChart, null) }, onClick = { menu = false; onStats() })
                        DropdownMenuItem(text = { Text("Focus on this") }, leadingIcon = { Icon(Icons.Default.Timer, null) }, onClick = { menu = false; onFocus() })
                        DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = { menu = false; onDelete() })
                    }
                }
                CheckButton(done = done, color = color, partial = if (habit.goalCount > 1) (log?.count ?: 0).toFloat() / habit.goalCount else 0f,
                    label = habit.name, onClick = onCheck)
            }
            AnimatedVisibility(expanded) {
                Column(Modifier.padding(top = 10.dp)) {
                    if (habit.goalCount > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Progress", color = fg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = onMinus) { Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = fg) }
                            Text("${log?.count ?: 0} / ${habit.goalCount}", color = fg, style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = onPlus) { Icon(Icons.Default.Add, contentDescription = "Increase", tint = fg) }
                            TextButton(onClick = onComplete) { Text(if (done) "Reset" else "Complete", color = fg) }
                        }
                    }
                    subtasks.forEach { s ->
                        val checked = log?.doneSubtaskIds?.contains(s.id) == true
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onSubtask(s.id) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onSubtask(s.id) })
                            Text(s.title, color = fg, textDecoration = if (checked) TextDecoration.LineThrough else null)
                        }
                    }
                    if (habit.notes.isNotBlank()) Text(habit.notes, color = fg.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onSkip) { Text(if (skipped) "Unskip" else "Skip", color = fg) }
                        TextButton(onClick = onEdit) { Text("Edit", color = fg) }
                        TextButton(onClick = onStats) { Text("Stats", color = fg) }
                        TextButton(onClick = onFocus) { Text("Focus", color = fg) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckButton(done: Boolean, color: Color, partial: Float, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape)
            .background(if (done) Color.White else color.copy(alpha = 0.12f + 0.5f * partial.coerceIn(0f, 1f)))
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (done) "Mark $label not done" else "Complete $label" },
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(Icons.Default.Check, null, tint = color, modifier = Modifier.size(24.dp))
        else if (partial > 0f) Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

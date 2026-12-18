package dev.personal.dearme.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.content.HabitIdea
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.RepeatType
import dev.personal.dearme.data.TimeOfDay
import dev.personal.dearme.data.WEEKEND_DAYS
import dev.personal.dearme.data.WORK_WEEKDAYS
import dev.personal.dearme.data.ALL_WEEKDAYS
import dev.personal.dearme.data.Repository
import dev.personal.dearme.notify.Notifier
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.Nav
import dev.personal.dearme.ui.components.BackTopBar
import dev.personal.dearme.ui.components.ColorPicker
import dev.personal.dearme.ui.components.Pill
import dev.personal.dearme.ui.components.SectionHeader
import dev.personal.dearme.ui.theme.habitColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdeaPickerScreen(nav: Nav) {
    var query by rememberSaveable { mutableStateOf("") }
    Scaffold(topBar = { BackTopBar("Add habit", nav::back) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Let's find your new habit first", style = MaterialTheme.typography.headlineSmall)
            Text("Pick one to start from, or create your own.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth().testTag("ideaSearch"),
                placeholder = { Text("Search ideas") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = { nav.editor(0, idea = -1, name = query) }, modifier = Modifier.fillMaxWidth().height(52.dp).testTag("customHabit")) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp))
                Text(if (query.isBlank()) "Create a custom habit" else "Create \"$query\"")
            }
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = { nav.editor(0, idea = -1, task = true) }, modifier = Modifier.fillMaxWidth()) { Text("📝  Add a one-time to-do") }
            val all = Catalog.allIdeas
            Catalog.ideaCategories.forEach { cat ->
                val ideas = cat.ideas.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
                if (ideas.isNotEmpty()) {
                    SectionHeader("${cat.emoji}  ${cat.name}")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ideas.forEach { idea ->
                            Pill("${idea.emoji} ${idea.name}", false, { nav.editor(0, idea = all.indexOf(idea)) }, color = habitColor(idea.color))
                        }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

private val emojiChoices = listOf(
    "✨", "💧", "📚", "🏃", "🧘", "🛏️", "🍎", "💪", "📝", "🧹", "🪴", "🐕", "💊", "😴", "🎨", "🎧",
    "📵", "🙏", "🧴", "🦷", "🍽️", "🧺", "💰", "🎓", "🗣️", "☎️", "🌳", "🚴", "🏋️", "🥦", "☕", "❤️",
)
private val unitChoices = listOf("times", "glasses", "minutes", "hours", "pages", "steps", "reps", "km", "pomodoros", "servings")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorScreen(vm: AppViewModel, nav: Nav, habitId: Long, ideaIndex: Int, presetName: String, task: Boolean, presetDay: Long) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val subtaskMap by vm.subtasks.collectAsStateWithLifecycle()
    val existing = habits.firstOrNull { it.id == habitId }
    val idea: HabitIdea? = Catalog.allIdeas.getOrNull(ideaIndex)
    val context = LocalContext.current

    val start = remember {
        existing ?: idea?.let { Repository.ideaToHabit(it, LocalDate.ofEpochDay(presetDay)) }
            ?: Habit(name = presetName, startDate = presetDay, repeatType = if (task) RepeatType.ONCE else RepeatType.DAILY, colorIndex = (0..7).random())
    }
    var loadedFor by remember { mutableStateOf(-1L) }
    var name by rememberSaveable { mutableStateOf(start.name) }
    var emoji by rememberSaveable { mutableStateOf(start.emoji) }
    var color by rememberSaveable { mutableStateOf(start.colorIndex) }
    var tod by rememberSaveable { mutableStateOf(start.timeOfDay) }
    var repeat by rememberSaveable { mutableStateOf(start.repeatType) }
    var weekdays by rememberSaveable { mutableStateOf(start.weekdays) }
    var perWeek by rememberSaveable { mutableStateOf(start.timesPerWeek) }
    var interval by rememberSaveable { mutableStateOf(start.intervalDays) }
    var monthDays by rememberSaveable { mutableStateOf(start.monthDays) }
    var goal by rememberSaveable { mutableStateOf(start.goalCount) }
    var unit by rememberSaveable { mutableStateOf(start.goalUnit) }
    var startDate by rememberSaveable { mutableStateOf(start.startDate) }
    var endDate by rememberSaveable { mutableStateOf(start.endDate) }
    var notes by rememberSaveable { mutableStateOf(start.notes) }
    val reminders = remember { mutableStateListOf<String>().apply { addAll(start.reminderList) } }
    val subtasks = remember { mutableStateListOf<String>().apply { addAll(idea?.subtasks.orEmpty()) } }
    var newSubtask by rememberSaveable { mutableStateOf("") }
    var showTime by remember { mutableStateOf(false) }
    var showStart by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Existing habits load asynchronously; fill the form once they arrive.
    LaunchedEffect(existing?.id, subtaskMap) {
        if (existing != null && loadedFor != existing.id) {
            loadedFor = existing.id
            name = existing.name; emoji = existing.emoji; color = existing.colorIndex; tod = existing.timeOfDay
            repeat = existing.repeatType; weekdays = existing.weekdays; perWeek = existing.timesPerWeek; interval = existing.intervalDays
            monthDays = existing.monthDays; goal = existing.goalCount; unit = existing.goalUnit; startDate = existing.startDate
            endDate = existing.endDate; notes = existing.notes
            reminders.clear(); reminders.addAll(existing.reminderList)
            subtasks.clear(); subtasks.addAll(subtaskMap[existing.id].orEmpty().map { it.title })
        }
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    fun save() {
        if (name.isBlank()) { error = "Give your habit a name"; return }
        if (repeat == RepeatType.WEEKDAYS && weekdays == 0) { error = "Pick at least one day"; return }
        if (repeat == RepeatType.MONTH_DAYS && monthDays.split(',').none { it.trim().toIntOrNull() in 1..31 }) { error = "Enter days of the month, e.g. 1, 15"; return }
        if (endDate != null && endDate!! < startDate) { error = "End date is before the start date"; return }
        val base = existing ?: start.copy(id = 0)
        val h = base.copy(
            name = name.trim(), emoji = emoji.ifBlank { "✨" }, colorIndex = color, timeOfDay = tod, repeatType = repeat,
            weekdays = weekdays, timesPerWeek = perWeek, intervalDays = interval,
            monthDays = monthDays.split(',').mapNotNull { it.trim().toIntOrNull()?.takeIf { d -> d in 1..31 } }.distinct().sorted().joinToString(","),
            goalCount = goal.coerceAtLeast(1), goalUnit = unit.ifBlank { "times" }, startDate = startDate, endDate = endDate,
            notes = notes.trim(), reminders = reminders.distinct().sorted().joinToString(","),
        )
        if (reminders.isNotEmpty() && Build.VERSION.SDK_INT >= 33 && !Notifier.canPost(context)) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.saveHabit(h, subtasks.toList())
        nav.backToToday()
    }

    Scaffold(
        topBar = {
            BackTopBar(if (existing != null) "Edit habit" else if (repeat == RepeatType.ONCE) "New to-do" else "New habit", nav::back) {
                if (existing != null) IconButton(onClick = { showDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete habit") }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = ::save,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp).testTag("saveHabit"),
                    shape = RoundedCornerShape(18.dp),
                ) { Text(if (existing != null) "Save changes" else if (repeat == RepeatType.ONCE) "Add to-do" else "Add habit", fontSize = 17.sp) }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // Live preview card
            Surface(shape = MaterialTheme.shapes.large, color = habitColor(color), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                        Text(emoji, fontSize = 26.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(name.ifBlank { "Your habit" }, color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Text("${tod.label} • ${if (goal > 1 || unit != "times") "$goal $unit" else "Once a day"}", color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it; error = null }, label = { Text("Name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("habitName"), shape = RoundedCornerShape(16.dp),
                isError = error != null && name.isBlank(),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp).testTag("editorError")) }

            SectionHeader("Icon")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = emoji, onValueChange = { if (it.length <= 8) emoji = it }, singleLine = true,
                    modifier = Modifier.width(72.dp), shape = RoundedCornerShape(14.dp), textStyle = MaterialTheme.typography.titleLarge,
                )
                emojiChoices.forEach { e ->
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(if (e == emoji) habitColor(color).copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { emoji = e },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 22.sp) }
                }
            }

            SectionHeader("Colour")
            ColorPicker(color) { color = it }

            SectionHeader("Time of day")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeOfDay.entries.forEach { t -> Pill("${t.emoji} ${t.label}", tod == t, { tod = t }) }
            }

            SectionHeader("Repeat")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RepeatType.entries.forEach { r -> Pill(r.label, repeat == r, { repeat = r }) }
            }
            Spacer(Modifier.height(10.dp))
            when (repeat) {
                RepeatType.WEEKDAYS -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, l ->
                            val on = weekdays and (1 shl i) != 0
                            Box(
                                Modifier.size(42.dp).clip(CircleShape)
                                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { weekdays = weekdays xor (1 shl i) }
                                    .semantics { contentDescription = "Weekday ${i + 1}"; selected = on },
                                contentAlignment = Alignment.Center,
                            ) { Text(l, color = if (on) Color.White else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Pill("Weekdays", weekdays == WORK_WEEKDAYS, { weekdays = WORK_WEEKDAYS })
                        Pill("Weekends", weekdays == WEEKEND_DAYS, { weekdays = WEEKEND_DAYS })
                        Pill("Every day", weekdays == ALL_WEEKDAYS, { weekdays = ALL_WEEKDAYS })
                    }
                }
                RepeatType.TIMES_PER_WEEK -> Stepper("Times per week", perWeek, 1..7) { perWeek = it }
                RepeatType.EVERY_N_DAYS -> Stepper("Repeat every … days", interval, 2..60) { interval = it }
                RepeatType.MONTH_DAYS -> OutlinedTextField(
                    value = monthDays, onValueChange = { monthDays = it }, label = { Text("Days of month (e.g. 1, 15, 28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                )
                RepeatType.ONCE -> Text("Shows up once, on the start date.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                RepeatType.DAILY -> Unit
            }

            SectionHeader("Goal")
            Stepper("Amount per day", goal, 1..100_000) { goal = it }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                unitChoices.forEach { u -> Pill(u, unit == u, { unit = u }) }
            }
            OutlinedTextField(
                value = unit, onValueChange = { unit = it.take(20) }, label = { Text("Unit") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(16.dp),
            )

            SectionHeader("Dates")
            val fmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
            OptionRow("Starts", LocalDate.ofEpochDay(startDate).format(fmt)) { showStart = true }
            if (repeat != RepeatType.ONCE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { OptionRow("Ends", endDate?.let { LocalDate.ofEpochDay(it).format(fmt) } ?: "Never") { showEnd = true } }
                    if (endDate != null) IconButton(onClick = { endDate = null }) { Icon(Icons.Default.Close, contentDescription = "Clear end date") }
                }
            }

            SectionHeader("Reminders") {
                TextButton(onClick = { showTime = true }, modifier = Modifier.testTag("addReminder")) { Icon(Icons.Default.Add, null); Text("Add") }
            }
            if (reminders.isEmpty()) Text("No reminders. Add a time and you'll get a notification you can tick off right there.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reminders.sorted().forEach { t ->
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                        Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("⏰ $t", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { reminders.remove(t) }) { Icon(Icons.Default.Close, contentDescription = "Remove reminder $t", modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }

            SectionHeader("Subtasks")
            subtasks.forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("•  $s", modifier = Modifier.weight(1f))
                    IconButton(onClick = { subtasks.removeAt(i) }) { Icon(Icons.Default.Close, contentDescription = "Remove subtask $s") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newSubtask, onValueChange = { newSubtask = it }, placeholder = { Text("Add a step") }, singleLine = true,
                    modifier = Modifier.weight(1f).testTag("subtaskField"), shape = RoundedCornerShape(16.dp),
                )
                IconButton(onClick = { if (newSubtask.isNotBlank()) { subtasks.add(newSubtask.trim()); newSubtask = "" } }) {
                    Icon(Icons.Default.Add, contentDescription = "Add subtask")
                }
            }

            SectionHeader("Notes")
            OutlinedTextField(
                value = notes, onValueChange = { notes = it }, placeholder = { Text("Why this matters to you, tips…") },
                modifier = Modifier.fillMaxWidth().height(100.dp), shape = RoundedCornerShape(16.dp),
            )
            if (existing != null) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Archived (hidden from Today)", modifier = Modifier.weight(1f))
                    Switch(checked = existing.archived, onCheckedChange = { vm.setArchived(existing, it) })
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showTime) {
        val st = rememberTimePickerState(initialHour = 8, initialMinute = 0)
        AlertDialog(
            onDismissRequest = { showTime = false },
            title = { Text("Reminder time") },
            text = { TimePicker(st) },
            confirmButton = {
                TextButton(onClick = {
                    reminders.add("%02d:%02d".format(st.hour, st.minute)); showTime = false
                }, modifier = Modifier.testTag("confirmTime")) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
        )
    }
    if (showStart || showEnd) {
        val initial = if (showStart) startDate else (endDate ?: startDate + 30)
        val ds = rememberDatePickerState(initialSelectedDateMillis = LocalDate.ofEpochDay(initial).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showStart = false; showEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    ds.selectedDateMillis?.let { ms ->
                        val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        if (showStart) startDate = d else endDate = d
                    }
                    showStart = false; showEnd = false
                }) { Text("OK") }
            },
        ) { DatePicker(ds) }
    }
    if (showDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete \"${existing.name}\"?") },
            text = { Text("All its history will be removed. This can't be undone.") },
            confirmButton = { TextButton(onClick = { vm.deleteHabit(existing); showDelete = false; nav.backToToday() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f))
            IconButton(onClick = { onChange((value - 1).coerceIn(range)) }) { Icon(Icons.Default.Remove, contentDescription = "Less $label") }
            Text("$value", style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("stepper_$label"))
            IconButton(onClick = { onChange((value + 1).coerceIn(range)) }) { Icon(Icons.Default.Add, contentDescription = "More $label") }
        }
    }
}

@Composable
fun OptionRow(label: String, value: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Row(Modifier.padding(16.dp)) {
            Text(label, modifier = Modifier.weight(1f))
            Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
        }
    }
}

package dev.personal.dearme.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.personal.dearme.data.FocusPhase
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.notify.FocusLogic
import dev.personal.dearme.notify.Notifier
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.components.Pill
import dev.personal.dearme.ui.components.ProgressRing
import dev.personal.dearme.ui.components.StatTile
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Tomato = Color(0xFFF2545B)

@Composable
fun FocusScreen(vm: AppViewModel) {
    val focus by vm.focus.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val sessions by vm.focusSessions.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pickTask by remember { mutableStateOf(false) }
    var customLabel by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var editTime by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(focus.isRunning) {
        while (focus.isRunning) {
            now = System.currentTimeMillis()
            vm.focusTick()
            delay(250)
        }
        now = System.currentTimeMillis()
    }

    val totalMs = FocusLogic.durationMs(focus, settings)
    val remaining = when {
        focus.isRunning -> (focus.endsAt - now).coerceAtLeast(0)
        focus.isPaused -> focus.pausedRemaining
        else -> totalMs
    }
    val progress = if (totalMs == 0L) 0f else 1f - remaining.toFloat() / totalMs
    val phaseColor = when (focus.phase) { FocusPhase.FOCUS -> Tomato; FocusPhase.SHORT_BREAK -> Color(0xFF3DBE6B); FocusPhase.LONG_BREAK -> Color(0xFF2BA4E8) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Pomodoro timer", style = MaterialTheme.typography.headlineMedium)
                Text("Focus without distractions.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Tune, contentDescription = "Timer settings") }
        }
        Spacer(Modifier.height(12.dp))
        // Task selector
        Box {
            Surface(
                onClick = { if (focus.isIdle) pickTask = true }, shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().testTag("focusTask"),
            ) {
                Text(
                    if (focus.label.isBlank()) "📌 Choose what to focus on (optional)" else "📌 ${focus.label}",
                    modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleSmall,
                )
            }
            DropdownMenu(expanded = pickTask, onDismissRequest = { pickTask = false }) {
                DropdownMenuItem(text = { Text("No task") }, onClick = { vm.focusSelect(0, ""); pickTask = false })
                DropdownMenuItem(text = { Text("✏️ Type a task…") }, onClick = { customLabel = true; pickTask = false })
                habits.filter { Schedule.isDue(it, LocalDate.now()) }.forEach { h ->
                    DropdownMenuItem(text = { Text("${h.emoji} ${h.name}") }, onClick = { vm.focusSelect(h.id, h.name); pickTask = false })
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FocusPhase.entries.forEach { p -> Pill(p.label, focus.phase == p, { if (focus.isIdle) vm.focusPhase(p) }, color = phaseColor) }
        }
        Spacer(Modifier.height(20.dp))
        // Round tracker
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..settings.roundsBeforeLongBreak).forEach { i ->
                val doneRound = i < focus.round || (i == focus.round && focus.phase != FocusPhase.FOCUS)
                Text("🍅", fontSize = 24.sp, color = Color.Black.copy(alpha = if (doneRound) 1f else 0.25f),
                    modifier = Modifier.padding(2.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        ProgressRing(progress, Modifier.size(260.dp), color = phaseColor, stroke = 14.dp, animate = false) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    formatClock(remaining), fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = phaseColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = focus.isIdle, onClickLabel = "Change timer length") { editTime = true }
                        .padding(horizontal = 8.dp)
                        .testTag("focusTime"),
                )
                Text(if (focus.isPaused) "Paused" else focus.phase.label, style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    when {
                        focus.isIdle && focus.customSeconds > 0 -> "Custom time · tap to change"
                        focus.isIdle -> "Tap the time to change it"
                        else -> "Round ${focus.round}"
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilledTonalIconButton(onClick = vm::focusReset, modifier = Modifier.size(52.dp)) { Icon(Icons.Default.Refresh, contentDescription = "Reset timer") }
            Button(
                onClick = {
                    if (focus.isRunning) vm.focusPause() else {
                        if (Build.VERSION.SDK_INT >= 33 && !Notifier.canPost(context)) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        vm.focusStart()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = phaseColor),
                modifier = Modifier.height(60.dp).width(190.dp).testTag("focusStart"),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(if (focus.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text(if (focus.isRunning) "Pause" else if (focus.isPaused) "Resume" else if (focus.phase == FocusPhase.FOCUS) "Start to focus" else "Start break", fontSize = 17.sp)
            }
            FilledTonalIconButton(onClick = vm::focusSkip, modifier = Modifier.size(52.dp)) { Icon(Icons.Default.SkipNext, contentDescription = "Skip to next phase") }
        }
        Spacer(Modifier.height(24.dp))
        val todayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val todaySessions = sessions.filter { it.startedAt >= todayStart }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Today", "${todaySessions.sumOf { it.minutes }}m", Modifier.weight(1f), "⏱️")
            StatTile("Sessions", "${todaySessions.size}", Modifier.weight(1f), "🍅")
            StatTile("All time", "${sessions.sumOf { it.minutes } / 60}h", Modifier.weight(1f))
        }
        if (sessions.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Recent sessions", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            sessions.take(8).forEach { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text("🍅 ${s.label.ifBlank { "Focus" }}", modifier = Modifier.weight(1f))
                    Text("${s.minutes} min · " + Instant.ofEpochMilli(s.startedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM HH:mm")),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (customLabel) {
        var t by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { customLabel = false },
            title = { Text("What are you working on?") },
            text = { OutlinedTextField(t, { t = it }, singleLine = true, placeholder = { Text("e.g. Study for exam") }) },
            confirmButton = { TextButton(onClick = { vm.focusSelect(0, t.trim()); customLabel = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { customLabel = false }) { Text("Cancel") } },
        )
    }
    if (editTime && focus.isIdle) {
        DurationDialog(
            phase = focus.phase,
            currentSeconds = (totalMs / 1000).toInt(),
            defaultMinutes = FocusLogic.minutesFor(focus.phase, settings),
            isCustom = focus.customSeconds > 0,
            color = phaseColor,
            onSet = { seconds, save -> vm.focusSetDuration(seconds, save); editTime = false },
            onUseDefault = { vm.focusClearDuration(); editTime = false },
            onDismiss = { editTime = false },
        )
    }
    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Timer settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stepper("Focus (min)", settings.focusMinutes, 1..180) { v -> vm.updateSettings { it.copy(focusMinutes = v) } }
                    Stepper("Short break", settings.shortBreakMinutes, 1..60) { v -> vm.updateSettings { it.copy(shortBreakMinutes = v) } }
                    Stepper("Long break", settings.longBreakMinutes, 1..90) { v -> vm.updateSettings { it.copy(longBreakMinutes = v) } }
                    Stepper("Rounds", settings.roundsBeforeLongBreak, 1..12) { v -> vm.updateSettings { it.copy(roundsBeforeLongBreak = v) } }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Done") } },
        )
    }
}

private fun formatClock(ms: Long) = "%02d:%02d".format(ms / 60_000, ms / 1000 % 60)

/** Quick lengths offered in the tap-the-time dialog, in minutes. */
private fun quickMinutes(phase: FocusPhase) = when (phase) {
    FocusPhase.FOCUS -> listOf(15, 25, 30, 45, 60, 90)
    FocusPhase.SHORT_BREAK -> listOf(3, 5, 10, 15)
    FocusPhase.LONG_BREAK -> listOf(10, 15, 20, 30)
}

/** Type a length for the current phase, or pick a quick one; applies to this session unless saved as the default. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationDialog(
    phase: FocusPhase,
    currentSeconds: Int,
    defaultMinutes: Int,
    isCustom: Boolean,
    color: Color,
    onSet: (seconds: Int, saveAsDefault: Boolean) -> Unit,
    onUseDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    // The minutes box opens focused with its text selected, so typing replaces it at once.
    var minutesField by remember {
        val text = (currentSeconds / 60).toString()
        mutableStateOf(TextFieldValue(text, selection = TextRange(0, text.length)))
    }
    val minutes = minutesField.text
    val focusMinutes = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusMinutes.requestFocus() }
    var seconds by remember { mutableStateOf((currentSeconds % 60).let { if (it == 0) "" else it.toString() }) }
    var saveDefault by remember { mutableStateOf(false) }
    val total = (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
    val secondsOk = (seconds.toIntOrNull() ?: 0) < 60
    val valid = secondsOk && FocusLogic.isValidCustom(phase, total)
    val wholeMinutes = total % 60 == 0
    val max = FocusLogic.maxMinutesFor(phase)
    fun digits(v: String, len: Int) = v.filter { it.isDigit() }.take(len)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${phase.label} length") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        minutesField, { minutesField = it.copy(text = digits(it.text, 3)) }, label = { Text("Minutes") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f).focusRequester(focusMinutes).testTag("durationMinutes"),
                    )
                    Text(":", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(
                        seconds, { seconds = digits(it, 2) }, label = { Text("Seconds") }, singleLine = true,
                        placeholder = { Text("00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (valid) onSet(total, saveDefault && wholeMinutes) }),
                        modifier = Modifier.weight(1f).testTag("durationSeconds"),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickMinutes(phase).forEach { m ->
                        Pill("$m min", total == m * 60, { minutesField = TextFieldValue(m.toString(), selection = TextRange(m.toString().length)); seconds = "" }, color = color)
                    }
                }
                Text(
                    when {
                        !secondsOk -> "Seconds must be under 60."
                        !valid -> "Choose between ${FocusLogic.MIN_CUSTOM_SECONDS} seconds and $max minutes."
                        else -> "Default is $defaultMinutes min."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (valid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(saveDefault && wholeMinutes, { saveDefault = it }, enabled = wholeMinutes, modifier = Modifier.testTag("durationSaveDefault"))
                    Text(
                        if (wholeMinutes) "Save as my default" else "Save as my default (whole minutes only)",
                        color = if (wholeMinutes) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isCustom) {
                    TextButton(onClick = onUseDefault) { Text("Use default ($defaultMinutes min)") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSet(total, saveDefault && wholeMinutes) }, enabled = valid, modifier = Modifier.testTag("durationSet")) { Text("Set") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

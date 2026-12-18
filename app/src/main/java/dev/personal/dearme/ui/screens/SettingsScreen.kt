package dev.personal.dearme.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.personal.dearme.data.ThemeMode
import dev.personal.dearme.notify.Notifier
import dev.personal.dearme.notify.ReminderMath
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.Nav
import dev.personal.dearme.ui.components.BackTopBar
import dev.personal.dearme.ui.components.Pill
import dev.personal.dearme.ui.components.SectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun SettingsScreen(vm: AppViewModel, nav: Nav) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editTime by remember { mutableStateOf<String?>(null) }
    var confirmErase by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { refresh++; onPauseOrDispose { } }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = runCatching {
                val json = vm.exportJson()
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)!!.use { it.write(json.toByteArray()) } }
            }.isSuccess
            Toast.makeText(context, if (ok) "Backup saved" else "Couldn't save backup", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = runCatching {
                val json = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }
                vm.importJson(json)
            }
            Toast.makeText(context, result.fold({ "Backup restored" }, { "Import failed: ${it.message}" }), Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(topBar = { BackTopBar("Settings", nav::back) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionHeader("Profile")
            OutlinedTextField(
                value = s.userName, onValueChange = { v -> vm.updateSettings { it.copy(userName = v.take(30)) } },
                label = { Text("Your name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("settingsName"),
                shape = RoundedCornerShape(16.dp),
            )

            SectionHeader("Appearance")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { m -> Pill(m.name.lowercase().replaceFirstChar(Char::uppercase), s.theme == m, { vm.updateSettings { it.copy(theme = m) } }) }
            }
            ToggleRow("Week starts on Sunday", s.weekStartsSunday) { v -> vm.updateSettings { it.copy(weekStartsSunday = v) } }
            ToggleRow("Hide completed habits", s.hideCompleted) { v -> vm.updateSettings { it.copy(hideCompleted = v) } }
            ToggleRow("Celebrate with confetti", s.celebrate) { v -> vm.updateSettings { it.copy(celebrate = v) } }

            SectionHeader("Daily reminders")
            ToggleRow("Morning: plan your day", s.morningReminder, s.morningTime, onTime = { editTime = "morning" }) { v -> vm.updateSettings { it.copy(morningReminder = v) } }
            ToggleRow("Evening: journal & reflect", s.eveningReminder, s.eveningTime, onTime = { editTime = "evening" }) { v -> vm.updateSettings { it.copy(eveningReminder = v) } }

            SectionHeader("Make reminders reliable")
            key(refresh) {
                val canPost = Notifier.canPost(context)
                val exact = Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
                val battery = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
                StatusRow("Notifications", canPost, "Allow") {
                    if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else openAppSettings(context)
                }
                StatusRow("Exact alarms", exact, "Allow") {
                    if (Build.VERSION.SDK_INT >= 31) runCatching {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                    }
                }
                StatusRow("Battery: unrestricted", battery, "Allow") { requestIgnoreBattery(context) }
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("📱 Xiaomi / Redmi (HyperOS)", style = MaterialTheme.typography.titleSmall)
                        Text("Turn on Autostart and set Battery saver to \"No restrictions\" for Dear Me, otherwise the phone may block reminders when the app is closed.",
                            style = MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(onClick = { openXiaomiAutostart(context) }) { Text("Open Autostart") }
                            TextButton(onClick = { openAppSettings(context) }) { Text("App settings") }
                        }
                    }
                }
            }

            SectionHeader("Your data")
            Text("Everything is stored only on this phone. Make a backup before switching phones.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                TextButton(onClick = { exportLauncher.launch("dearme-backup-${LocalDate.now()}.json") }) { Text("Export backup") }
                TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }) { Text("Restore backup") }
            }
            TextButton(onClick = nav::manage) { Text("Manage & archive habits") }
            TextButton(onClick = nav::quiz) { Text("Retake the routine quiz") }
            TextButton(onClick = { confirmErase = true }) { Text("Erase all data", color = MaterialTheme.colorScheme.error) }

            SectionHeader("About")
            Text("Dear Me — personal edition 1.0. Offline, no account, no ads, every feature unlocked.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
        }
    }

    editTime?.let { which ->
        val current = ReminderMath.parseTime(if (which == "morning") s.morningTime else s.eveningTime)
        val st = rememberTimePickerState(current?.hour ?: 8, current?.minute ?: 0)
        AlertDialog(
            onDismissRequest = { editTime = null },
            title = { Text(if (which == "morning") "Morning reminder" else "Evening reminder") },
            text = { TimePicker(st) },
            confirmButton = {
                TextButton(onClick = {
                    val t = "%02d:%02d".format(st.hour, st.minute)
                    vm.updateSettings { if (which == "morning") it.copy(morningTime = t) else it.copy(eveningTime = t) }
                    editTime = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editTime = null }) { Text("Cancel") } },
        )
    }
    if (confirmErase) {
        AlertDialog(
            onDismissRequest = { confirmErase = false },
            title = { Text("Erase everything?") },
            text = { Text("All habits, history, journal entries and focus sessions will be deleted permanently.") },
            confirmButton = { TextButton(onClick = { vm.eraseAll(); confirmErase = false }) { Text("Erase", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmErase = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun key(k: Int, content: @Composable () -> Unit) = androidx.compose.runtime.key(k) { content() }

@Composable
private fun ToggleRow(label: String, checked: Boolean, time: String? = null, onTime: () -> Unit = {}, onChange: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f))
            if (time != null) TextButton(onClick = onTime, enabled = checked) { Text(time) }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, action: String, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (ok) "✅" else "⚠️")
        Text("  $label", modifier = Modifier.weight(1f))
        if (!ok) TextButton(onClick = onFix) { Text(action) }
    }
}

private fun openAppSettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@SuppressLint("BatteryLife")
private fun requestIgnoreBattery(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")))
    }.onFailure { openAppSettings(context) }
}

private fun openXiaomiAutostart(context: Context) {
    val candidates = listOf(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        ComponentName("com.miui.securitycenter", "com.miui.appmanager.ApplicationsDetailsActivity"),
    )
    for (c in candidates) {
        val ok = runCatching { context.startActivity(Intent().setComponent(c).putExtra("package_name", context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (ok) return
    }
    openAppSettings(context)
    Toast.makeText(context, "Look for Autostart in the app's settings", Toast.LENGTH_LONG).show()
}

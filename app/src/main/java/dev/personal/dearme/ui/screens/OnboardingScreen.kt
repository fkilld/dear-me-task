package dev.personal.dearme.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.ui.AppViewModel
import dev.personal.dearme.ui.components.LinearBar
import dev.personal.dearme.ui.components.Pill

/**
 * Welcome → name → quiz → recommended routines → notifications.
 * With [quizOnly] it skips the welcome/name/notification steps (used for "retake the quiz").
 */
@Composable
fun OnboardingScreen(vm: AppViewModel, quizOnly: Boolean = false, onDone: () -> Unit) {
    val quiz = Catalog.quiz
    val firstStep = if (quizOnly) 2 else 0
    val resultsStep = 2 + quiz.size
    val lastStep = if (quizOnly) resultsStep else resultsStep + 1
    var step by rememberSaveable { mutableIntStateOf(firstStep) }
    var name by rememberSaveable { mutableStateOf(vm.settings.value.userName) }
    val answers = remember { mutableStateOf(mapOf<String, Set<String>>()) }
    val picked = remember { mutableStateListOf<String>() }
    var autoPicked by rememberSaveable { mutableStateOf(false) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { finish(vm, name, answers.value, picked, onDone) }

    BackHandler(enabled = step > firstStep) { step-- }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFE9D6), MaterialTheme.colorScheme.background)))
            .safeDrawingPadding().imePadding(),
    ) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            if (step > 0) {
                LinearBar((step - firstStep).toFloat() / (lastStep - firstStep), MaterialTheme.colorScheme.primary, height = 6.dp)
                Spacer(Modifier.height(16.dp))
            }
            AnimatedContent(step, label = "onboarding", modifier = Modifier.weight(1f)) { s ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    when {
                        s == 0 -> Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🌼", fontSize = 96.sp)
                            Spacer(Modifier.height(16.dp))
                            Text("Dear Me", style = MaterialTheme.typography.displaySmall)
                            Spacer(Modifier.height(8.dp))
                            Text("Break the chaos, start living with intention.", style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(28.dp))
                            listOf("✅ Track habits, routines & to-dos", "📓 Journal your mood", "🍅 Focus with Pomodoro", "📈 Watch your streaks grow")
                                .forEach { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(4.dp)) }
                        }
                        s == 1 -> Column {
                            Text("What should we call you?", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(16.dp))
                            OutlinedTextField(
                                value = name, onValueChange = { name = it.take(30) }, singleLine = true, placeholder = { Text("Your name") },
                                modifier = Modifier.fillMaxWidth().testTag("onboardName"), shape = RoundedCornerShape(16.dp),
                            )
                        }
                        s in 2 until resultsStep -> {
                            val q = quiz[s - 2]
                            Text(q.question, style = MaterialTheme.typography.headlineMedium)
                            if (q.multi) Text("Pick as many as you like.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(16.dp))
                            q.options.forEach { (key, label) ->
                                val sel = key in answers.value[q.id].orEmpty()
                                Surface(
                                    onClick = {
                                        val cur = answers.value[q.id].orEmpty()
                                        val next = if (q.multi) (if (sel) cur - key else cur + key) else setOf(key)
                                        answers.value = answers.value + (q.id to next)
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).testTag("quiz_$key"),
                                ) {
                                    Text(label, style = MaterialTheme.typography.titleMedium, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(18.dp))
                                }
                            }
                        }
                        s == resultsStep -> {
                            val recs = Catalog.recommend(answers.value)
                            LaunchedEffect(Unit) {
                                if (!autoPicked && recs.isNotEmpty() && answers.value.isNotEmpty()) { autoPicked = true; picked.add(recs.first().id) }
                            }
                            Text("Your personalized routines ✨", style = MaterialTheme.typography.headlineMedium)
                            Text("Based on your answers. Add any you like — you can change everything later.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            recs.forEach { r ->
                                val sel = r.id in picked
                                Surface(
                                    onClick = { if (sel) picked.remove(r.id) else picked.add(r.id) },
                                    shape = RoundedCornerShape(18.dp), color = Color(r.gradient.first),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).testTag("rec_${r.id}"),
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(r.emoji, fontSize = 34.sp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(r.title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF2B2530))
                                            Text(r.habits.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF2B2530).copy(alpha = 0.75f), maxLines = 2)
                                        }
                                        Checkbox(checked = sel, onCheckedChange = { if (it) picked.add(r.id) else picked.remove(r.id) })
                                    }
                                }
                            }
                        }
                        else -> Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🔔", fontSize = 80.sp)
                            Spacer(Modifier.height(12.dp))
                            Text("Stay on track with gentle reminders", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            Text("We'll nudge you in the morning to plan your day, in the evening to journal, and at the times you set for each habit.",
                                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (step == resultsStep) TextButton(onClick = { picked.clear(); if (step == lastStep) finish(vm, name, answers.value, picked, onDone) else step++ }) { Text("Skip") }
                Button(
                    onClick = {
                        when {
                            step < lastStep -> step++
                            !quizOnly && Build.VERSION.SDK_INT >= 33 -> notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else -> finish(vm, name, answers.value, picked, onDone)
                        }
                    },
                    modifier = Modifier.weight(1f).height(56.dp).testTag("onboardNext"),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(
                        when {
                            step == 0 -> "Get started"
                            step == resultsStep && picked.isNotEmpty() -> "Add ${picked.size} routine${if (picked.size > 1) "s" else ""}"
                            step == lastStep && !quizOnly -> "Allow notifications"
                            step == lastStep -> "Done"
                            else -> "Continue"
                        },
                        fontSize = 17.sp,
                    )
                }
            }
        }
    }
}

private fun finish(vm: AppViewModel, name: String, answers: Map<String, Set<String>>, picked: List<String>, onDone: () -> Unit) {
    vm.addRoutines(Catalog.routines.filter { it.id in picked })
    vm.updateSettings { it.copy(userName = name.trim(), onboarded = true, goals = answers["goals"].orEmpty() + answers["hardest"].orEmpty()) }
    onDone()
}

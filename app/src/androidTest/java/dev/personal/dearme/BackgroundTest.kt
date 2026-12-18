package dev.personal.dearme

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import dev.personal.dearme.data.FocusPhase
import dev.personal.dearme.data.FocusState
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.Settings
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.notify.Notifier
import dev.personal.dearme.notify.ReminderReceiver
import dev.personal.dearme.notify.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Reminders, notification actions and the focus alarm — the parts that run while the app is closed. */
@RunWith(AndroidJUnit4::class)
class BackgroundTest {
    @get:Rule val permission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    private val app = ApplicationProvider.getApplicationContext<DearMeApp>()
    private val g get() = app.graph
    private val nm get() = app.getSystemService(NotificationManager::class.java)

    @Before fun reset() {
        runBlocking { g.repository.eraseAll() }
        g.prefs.update { Settings(onboarded = true) }
        g.prefs.setFocus(FocusState())
        nm.cancelAll()
    }

    private fun waitUntil(timeoutMs: Long = 10_000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) { if (cond()) return; Thread.sleep(200) }
        throw AssertionError("Condition not met within $timeoutMs ms")
    }

    @Test fun savingHabitWithReminder_schedulesAlarm() = runBlocking {
        val id = g.repository.saveHabit(Habit(name = "Alarm check", reminders = "23:59"), emptyList())
        val pi = PendingIntent.getBroadcast(
            app, ReminderScheduler.habitCode(id, 0),
            Intent(app, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_HABIT).putExtra(ReminderReceiver.EXTRA_HABIT, id),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        assertNotNull("habit reminder alarm should be registered", pi)
    }

    @Test fun reminderShowsNotification_andDoneActionCompletesHabit() = runBlocking {
        val id = g.repository.saveHabit(Habit(name = "Stretch now", emoji = "🤸", reminders = "08:00"), emptyList())
        app.sendBroadcast(Intent(app, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_HABIT).putExtra(ReminderReceiver.EXTRA_HABIT, id))
        val nid = Notifier.habitNotificationId(id)
        waitUntil { nm.activeNotifications.any { it.id == nid } }
        val n = nm.activeNotifications.first { it.id == nid }.notification
        assertTrue(n.extras.getString("android.title")!!.contains("Stretch now"))
        assertEquals(2, n.actions.size)

        n.actions.first { it.title.toString().startsWith("Done") }.actionIntent.send()
        waitUntil { runBlocking { Schedule.isCompleted(g.repository.getHabit(id)!!, g.repository.logsForDay(LocalDate.now()).firstOrNull()) } }
        waitUntil { nm.activeNotifications.none { it.id == nid } }
    }

    @Test fun completedHabit_getsNoReminder() = runBlocking {
        val id = g.repository.saveHabit(Habit(name = "Already done", reminders = "08:00"), emptyList())
        g.repository.toggleDone(g.repository.getHabit(id)!!, LocalDate.now())
        app.sendBroadcast(Intent(app, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_HABIT).putExtra(ReminderReceiver.EXTRA_HABIT, id))
        Thread.sleep(2500)
        assertTrue(nm.activeNotifications.none { it.id == Notifier.habitNotificationId(id) })
    }

    @Test fun eveningNudge_showsWhenNoJournal() {
        app.sendBroadcast(Intent(app, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_EVENING))
        waitUntil { nm.activeNotifications.any { it.id == Notifier.EVENING_ID } }
    }

    @Test fun focusAlarm_endsPhase_recordsSession_andCreditsHabit() = runBlocking {
        val id = g.repository.saveHabit(Habit(name = "Deep work", goalCount = 2, goalUnit = "pomodoros"), emptyList())
        g.focus.selectTask(id, "Deep work")
        g.focus.start()
        assertTrue(g.prefs.focus.value.isRunning)
        // Pretend the 25 minutes are nearly over and let the real alarm fire.
        val endsAt = System.currentTimeMillis() + 2000
        g.prefs.setFocus(g.prefs.focus.value.copy(endsAt = endsAt))
        g.reminders.scheduleFocusEnd(endsAt)
        waitUntil(30_000) { g.prefs.focus.value.phase == FocusPhase.SHORT_BREAK && g.prefs.focus.value.isIdle }
        val sessions = g.repository.focusSessions.first()
        assertEquals(1, sessions.size)
        assertEquals(id, sessions.single().habitId)
        assertEquals(1, g.repository.logsForDay(LocalDate.now()).single { it.habitId == id }.count)
    }
}

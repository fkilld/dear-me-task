package dev.personal.dearme.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.graph
import dev.personal.dearme.widget.WidgetUpdater
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_HABIT = "habitId"
        const val ACTION_HABIT = "dev.personal.dearme.HABIT_REMINDER"
        const val ACTION_SNOOZED = "dev.personal.dearme.HABIT_SNOOZED"
        const val ACTION_DONE = "dev.personal.dearme.HABIT_DONE"
        const val ACTION_SNOOZE = "dev.personal.dearme.HABIT_SNOOZE"
        const val ACTION_MORNING = "dev.personal.dearme.MORNING"
        const val ACTION_EVENING = "dev.personal.dearme.EVENING"
        const val ACTION_MIDNIGHT = "dev.personal.dearme.MIDNIGHT"
        const val ACTION_FOCUS_END = "dev.personal.dearme.FOCUS_END"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val g = context.graph
        val pending = goAsync()
        val habitId = intent.getLongExtra(EXTRA_HABIT, 0)
        g.scope.launch {
            try {
                val repo = g.repository
                val today = LocalDate.now()
                when (intent.action) {
                    ACTION_HABIT, ACTION_SNOOZED -> {
                        val h = repo.getHabit(habitId) ?: return@launch
                        val log = repo.logsForDay(today).firstOrNull { it.habitId == h.id }
                        if (Schedule.isDue(h, today) && !Schedule.isCompleted(h, log) && log?.skipped != true) {
                            val goal = Schedule.goalText(h)
                            val text = if (goal.isEmpty()) "Time for this one ✨" else "${log?.count ?: 0} of $goal so far"
                            Notifier.showHabitReminder(context, h, text)
                        }
                        if (intent.action == ACTION_HABIT) g.reminders.rescheduleAll(repo.allHabits())
                    }
                    ACTION_DONE -> {
                        Notifier.cancel(context, Notifier.habitNotificationId(habitId))
                        val h = repo.getHabit(habitId) ?: return@launch
                        val log = repo.logsForDay(today).firstOrNull { it.habitId == h.id }
                        if (!Schedule.isCompleted(h, log)) repo.toggleDone(h, today)
                    }
                    ACTION_SNOOZE -> {
                        Notifier.cancel(context, Notifier.habitNotificationId(habitId))
                        g.reminders.snooze(habitId)
                    }
                    ACTION_MORNING -> {
                        val due = repo.allHabits().count { Schedule.isDue(it, today) }
                        val name = g.prefs.settings.value.userName.ifBlank { "there" }
                        Notifier.showDaily(context, Notifier.MORNING_ID, "Good morning, $name ☀️",
                            if (due > 0) "You have $due habits planned today. ${Catalog.quoteFor(today.toEpochDay())}"
                            else "Plan your day — add a habit or a to-do.", "today")
                        g.reminders.scheduleDaily()
                    }
                    ACTION_EVENING -> {
                        if (repo.journalFor(today) == null) {
                            Notifier.showDaily(context, Notifier.EVENING_ID, "How was your day? 📓",
                                Catalog.promptFor(today.toEpochDay()), "journal")
                        }
                        g.reminders.scheduleDaily()
                    }
                    ACTION_MIDNIGHT -> {
                        WidgetUpdater.update(context)
                        g.reminders.scheduleDaily()
                    }
                    ACTION_FOCUS_END -> g.focus.onPhaseEnd()
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Restores alarms after reboot, app update or clock change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val g = context.graph
        val pending = goAsync()
        g.scope.launch {
            try {
                g.reminders.rescheduleAll(g.repository.allHabits())
                g.focus.restoreAlarm()
                WidgetUpdater.update(context)
            } finally {
                pending.finish()
            }
        }
    }
}

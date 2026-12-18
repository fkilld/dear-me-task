package dev.personal.dearme.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.Prefs
import dev.personal.dearme.domain.Schedule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ReminderMath {
    fun parseTime(s: String): LocalTime? = runCatching {
        val (h, m) = s.trim().split(":").map { it.toInt() }
        LocalTime.of(h, m)
    }.getOrNull()

    /** Next moment strictly after [now] when [habit] is due at [time]; null if never again within ~13 months. */
    fun nextTrigger(habit: Habit, time: LocalTime, now: LocalDateTime): LocalDateTime? {
        var date = now.toLocalDate()
        repeat(400) {
            val at = LocalDateTime.of(date, time)
            if (at.isAfter(now) && Schedule.isDue(habit, date)) return at
            date = date.plusDays(1)
        }
        return null
    }

    /** Next occurrence of [time] (today if still ahead, else tomorrow). */
    fun nextDaily(time: LocalTime, now: LocalDateTime): LocalDateTime {
        val today = LocalDateTime.of(now.toLocalDate(), time)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }
}

/** Schedules every alarm the app uses through AlarmManager. */
class ReminderScheduler(private val context: Context, private val prefs: Prefs) {
    private val am = context.getSystemService(AlarmManager::class.java)
    private val store = context.getSharedPreferences("alarm_codes", Context.MODE_PRIVATE)

    companion object {
        const val MAX_REMINDERS = 6
        const val CODE_MORNING = 1
        const val CODE_EVENING = 2
        const val CODE_MIDNIGHT = 3
        const val CODE_FOCUS = 4
        fun habitCode(habitId: Long, index: Int) = (10_000 + habitId * 10 + index).toInt()
        fun snoozeCode(habitId: Long) = (5_000_000 + habitId).toInt()
    }

    fun canExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()

    private fun pending(action: String, code: Int, habitId: Long = 0, create: Boolean = true): PendingIntent? {
        val i = Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(ReminderReceiver.EXTRA_HABIT, habitId)
        val flags = PendingIntent.FLAG_IMMUTABLE or if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, code, i, flags)
    }

    private fun setAt(millis: Long, pi: PendingIntent) {
        if (canExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    private fun LocalDateTime.millis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Cancel all habit alarms set previously, then set the next one for every reminder of every habit. */
    fun rescheduleAll(habits: List<Habit>) {
        store.getStringSet("codes", emptySet())!!.forEach { c ->
            pending(ReminderReceiver.ACTION_HABIT, c.toInt(), create = false)?.let { am.cancel(it) }
        }
        val codes = mutableSetOf<String>()
        val now = LocalDateTime.now()
        habits.filter { !it.archived }.forEach { h ->
            h.reminderList.take(MAX_REMINDERS).forEachIndexed { idx, t ->
                val time = ReminderMath.parseTime(t) ?: return@forEachIndexed
                val next = ReminderMath.nextTrigger(h, time, now) ?: return@forEachIndexed
                val code = habitCode(h.id, idx)
                setAt(next.millis(), pending(ReminderReceiver.ACTION_HABIT, code, h.id)!!)
                codes += code.toString()
            }
        }
        store.edit().putStringSet("codes", codes).apply()
        scheduleDaily()
    }

    /** Reschedule just one reminder slot after it fired. */
    fun scheduleHabit(h: Habit, index: Int) {
        val t = h.reminderList.getOrNull(index) ?: return
        val time = ReminderMath.parseTime(t) ?: return
        val next = ReminderMath.nextTrigger(h, time, LocalDateTime.now().plusSeconds(30)) ?: return
        setAt(next.millis(), pending(ReminderReceiver.ACTION_HABIT, habitCode(h.id, index), h.id)!!)
    }

    fun snooze(habitId: Long, minutes: Int = 10) {
        setAt(System.currentTimeMillis() + minutes * 60_000L, pending(ReminderReceiver.ACTION_SNOOZED, snoozeCode(habitId), habitId)!!)
    }

    fun scheduleDaily() {
        val s = prefs.settings.value
        val now = LocalDateTime.now()
        val morning = pending(ReminderReceiver.ACTION_MORNING, CODE_MORNING)!!
        val evening = pending(ReminderReceiver.ACTION_EVENING, CODE_EVENING)!!
        am.cancel(morning); am.cancel(evening)
        if (s.morningReminder) ReminderMath.parseTime(s.morningTime)?.let { setAt(ReminderMath.nextDaily(it, now).millis(), morning) }
        if (s.eveningReminder) ReminderMath.parseTime(s.eveningTime)?.let { setAt(ReminderMath.nextDaily(it, now).millis(), evening) }
        // Refresh widget just after midnight so it shows the new day.
        val midnight = LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(0, 0, 30))
        am.set(AlarmManager.RTC, midnight.millis(), pending(ReminderReceiver.ACTION_MIDNIGHT, CODE_MIDNIGHT)!!)
    }

    fun scheduleFocusEnd(endsAt: Long) = setAt(endsAt, pending(ReminderReceiver.ACTION_FOCUS_END, CODE_FOCUS)!!)

    fun cancelFocusEnd() {
        pending(ReminderReceiver.ACTION_FOCUS_END, CODE_FOCUS, create = false)?.let { am.cancel(it) }
    }
}

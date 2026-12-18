package dev.personal.dearme.domain

import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.data.RepeatType
import java.time.LocalDate

enum class DayState { DONE, MISSED, NEUTRAL }

object Streaks {

    fun dayState(h: Habit, logs: Map<Long, HabitLog>, date: LocalDate, today: LocalDate): DayState {
        if (date.isAfter(today)) return DayState.NEUTRAL
        if (!Schedule.isDueIgnoringArchive(h, date)) return DayState.NEUTRAL
        val log = logs[date.toEpochDay()]
        if (log?.skipped == true) return DayState.NEUTRAL
        if (Schedule.isCompleted(h, log)) return DayState.DONE
        if (date == today) return DayState.NEUTRAL
        if (h.repeatType == RepeatType.TIMES_PER_WEEK) {
            val ws = Schedule.weekStart(date)
            if (ws == Schedule.weekStart(today)) return DayState.NEUTRAL
            val doneInWeek = (0L..6L).count { Schedule.isCompleted(h, logs[ws.plusDays(it).toEpochDay()]) }
            return if (doneInWeek >= h.timesPerWeek) DayState.NEUTRAL else DayState.MISSED
        }
        return DayState.MISSED
    }

    fun current(h: Habit, logs: Map<Long, HabitLog>, today: LocalDate): Int {
        var streak = 0
        var d = today
        val start = LocalDate.ofEpochDay(h.startDate)
        while (!d.isBefore(start)) {
            when (dayState(h, logs, d, today)) {
                DayState.DONE -> streak++
                DayState.MISSED -> return streak
                DayState.NEUTRAL -> Unit
            }
            d = d.minusDays(1)
        }
        return streak
    }

    fun longest(h: Habit, logs: Map<Long, HabitLog>, today: LocalDate): Int {
        var best = 0
        var run = 0
        var d = LocalDate.ofEpochDay(h.startDate)
        while (!d.isAfter(today)) {
            when (dayState(h, logs, d, today)) {
                DayState.DONE -> { run++; if (run > best) best = run }
                DayState.MISSED -> run = 0
                DayState.NEUTRAL -> Unit
            }
            d = d.plusDays(1)
        }
        return best
    }

    fun total(h: Habit, logs: Map<Long, HabitLog>): Int = logs.values.count { Schedule.isCompleted(h, it) }

    /** Share of scheduled days between [from] and [to] (inclusive) that were completed. */
    fun completionRate(h: Habit, logs: Map<Long, HabitLog>, from: LocalDate, to: LocalDate): Float {
        var due = 0
        var done = 0
        var d = from
        while (!d.isAfter(to)) {
            if (Schedule.isDueIgnoringArchive(h, d) && logs[d.toEpochDay()]?.skipped != true) {
                due++
                if (Schedule.isCompleted(h, logs[d.toEpochDay()])) done++
            }
            d = d.plusDays(1)
        }
        if (h.repeatType == RepeatType.TIMES_PER_WEEK && due > 0) {
            // expected = timesPerWeek per 7 days
            val expected = (due / 7f * h.timesPerWeek).coerceAtLeast(1f)
            return (done / expected).coerceAtMost(1f)
        }
        return if (due == 0) 0f else done.toFloat() / due
    }
}

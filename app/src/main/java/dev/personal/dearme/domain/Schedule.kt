package dev.personal.dearme.domain

import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.data.RepeatType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object Schedule {
    fun inRange(h: Habit, date: LocalDate): Boolean {
        val d = date.toEpochDay()
        if (d < h.startDate) return false
        val end = h.endDate
        return end == null || d <= end
    }

    fun weekdayBit(date: LocalDate): Int = 1 shl (date.dayOfWeek.value - 1)

    /** Whether the habit should appear on [date]. Times-per-week habits appear every day. */
    fun isDue(h: Habit, date: LocalDate): Boolean = !h.archived && isDueIgnoringArchive(h, date)

    /** Schedule rule alone; used for history/stats of archived habits too. */
    fun isDueIgnoringArchive(h: Habit, date: LocalDate): Boolean {
        if (!inRange(h, date)) return false
        return when (h.repeatType) {
            RepeatType.DAILY, RepeatType.TIMES_PER_WEEK -> true
            RepeatType.WEEKDAYS -> h.weekdays and weekdayBit(date) != 0
            RepeatType.EVERY_N_DAYS -> (date.toEpochDay() - h.startDate) % h.intervalDays.coerceAtLeast(1) == 0L
            RepeatType.MONTH_DAYS -> {
                val last = date.lengthOfMonth()
                h.monthDayList.any { d -> d.coerceAtMost(last) == date.dayOfMonth }
            }
            RepeatType.ONCE -> date.toEpochDay() == h.startDate
        }
    }

    fun isCompleted(h: Habit, log: HabitLog?): Boolean =
        log != null && !log.skipped && log.count >= h.goalCount.coerceAtLeast(1)

    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun describe(h: Habit): String = when (h.repeatType) {
        RepeatType.DAILY -> "Daily"
        RepeatType.WEEKDAYS -> when (h.weekdays) {
            0b1111111 -> "Daily"
            0b0011111 -> "On weekdays"
            0b1100000 -> "On weekends"
            else -> DayOfWeek.entries.filter { h.weekdays and (1 shl (it.value - 1)) != 0 }
                .joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar(Char::uppercase) }
        }
        RepeatType.TIMES_PER_WEEK -> "${h.timesPerWeek}× a week"
        RepeatType.EVERY_N_DAYS -> "Every ${h.intervalDays} days"
        RepeatType.MONTH_DAYS -> "Monthly on ${h.monthDays}"
        RepeatType.ONCE -> "Once"
    }

    fun goalText(h: Habit): String =
        if (h.goalCount <= 1 && (h.goalUnit == "times" || h.goalUnit.isBlank())) "" else "${h.goalCount} ${h.goalUnit}"
}

package dev.personal.dearme

import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.data.RepeatType
import dev.personal.dearme.data.WORK_WEEKDAYS
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.domain.Streaks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleTest {
    // 2026-12-07 is a Monday.
    private val monday = LocalDate.of(2026, 12, 7)

    private fun habit(
        type: RepeatType = RepeatType.DAILY,
        start: LocalDate = monday.minusDays(30),
        weekdays: Int = 0b1111111,
        interval: Int = 2,
        monthDays: String = "",
        perWeek: Int = 3,
        goal: Int = 1,
        end: LocalDate? = null,
    ) = Habit(
        id = 1, name = "h", repeatType = type, startDate = start.toEpochDay(), weekdays = weekdays,
        intervalDays = interval, monthDays = monthDays, timesPerWeek = perWeek, goalCount = goal,
        endDate = end?.toEpochDay(),
    )

    private fun logs(vararg days: LocalDate, count: Int = 1) =
        days.associate { it.toEpochDay() to HabitLog(1, it.toEpochDay(), count) }

    @Test fun daily_isDueEveryDayInRange() {
        val h = habit(start = monday, end = monday.plusDays(2))
        assertFalse(Schedule.isDue(h, monday.minusDays(1)))
        assertTrue(Schedule.isDue(h, monday))
        assertTrue(Schedule.isDue(h, monday.plusDays(2)))
        assertFalse(Schedule.isDue(h, monday.plusDays(3)))
    }

    @Test fun weekdays_onlySelectedDays() {
        val h = habit(type = RepeatType.WEEKDAYS, weekdays = WORK_WEEKDAYS)
        assertTrue(Schedule.isDue(h, monday))
        assertTrue(Schedule.isDue(h, monday.plusDays(4))) // Friday
        assertFalse(Schedule.isDue(h, monday.plusDays(5))) // Saturday
        assertFalse(Schedule.isDue(h, monday.plusDays(6))) // Sunday
    }

    @Test fun everyNDays_countsFromStart() {
        val h = habit(type = RepeatType.EVERY_N_DAYS, start = monday, interval = 3)
        assertTrue(Schedule.isDue(h, monday))
        assertFalse(Schedule.isDue(h, monday.plusDays(1)))
        assertTrue(Schedule.isDue(h, monday.plusDays(3)))
        assertTrue(Schedule.isDue(h, monday.plusDays(6)))
    }

    @Test fun monthDays_matchDayOfMonth() {
        val h = habit(type = RepeatType.MONTH_DAYS, monthDays = "1,15,31")
        assertTrue(Schedule.isDue(h, LocalDate.of(2026, 12, 15)))
        assertFalse(Schedule.isDue(h, LocalDate.of(2026, 12, 14)))
        // 31 falls back to last day for short months.
        assertTrue(Schedule.isDue(h, LocalDate.of(2027, 2, 28)))
    }

    @Test fun once_onlyOnStartDate() {
        val h = habit(type = RepeatType.ONCE, start = monday)
        assertTrue(Schedule.isDue(h, monday))
        assertFalse(Schedule.isDue(h, monday.plusDays(1)))
    }

    @Test fun completion_respectsGoal() {
        val h = habit(goal = 8)
        assertFalse(Schedule.isCompleted(h, HabitLog(1, 0, count = 7)))
        assertTrue(Schedule.isCompleted(h, HabitLog(1, 0, count = 8)))
        assertFalse(Schedule.isCompleted(h, null))
    }

    @Test fun currentStreak_countsBackFromToday_todayPendingDoesNotBreak() {
        val h = habit()
        val today = monday
        val l = logs(today.minusDays(1), today.minusDays(2), today.minusDays(3))
        assertEquals(3, Streaks.current(h, l, today))
        assertEquals(4, Streaks.current(h, l + logs(today), today))
    }

    @Test fun currentStreak_brokenByMissedDay() {
        val h = habit()
        val l = logs(monday.minusDays(1), monday.minusDays(3))
        assertEquals(1, Streaks.current(h, l, monday))
    }

    @Test fun skippedDaysAreNeutral() {
        val h = habit()
        val l = logs(monday.minusDays(1), monday.minusDays(3)) +
            mapOf(monday.minusDays(2).toEpochDay() to HabitLog(1, monday.minusDays(2).toEpochDay(), skipped = true))
        assertEquals(2, Streaks.current(h, l, monday))
    }

    @Test fun weekdayHabit_weekendDoesNotBreakStreak() {
        val h = habit(type = RepeatType.WEEKDAYS, weekdays = WORK_WEEKDAYS)
        val nextMonday = monday.plusDays(7)
        val l = logs(monday.plusDays(3), monday.plusDays(4), nextMonday)
        assertEquals(3, Streaks.current(h, l, nextMonday))
    }

    @Test fun longestStreak_findsBestRun() {
        val h = habit(start = monday.minusDays(10))
        val l = logs(
            monday.minusDays(10), monday.minusDays(9), monday.minusDays(8), monday.minusDays(7),
            monday.minusDays(5), monday.minusDays(4),
        )
        assertEquals(4, Streaks.longest(h, l, monday))
    }

    @Test fun timesPerWeek_metTargetWeekDoesNotBreak() {
        val h = habit(type = RepeatType.TIMES_PER_WEEK, perWeek = 2, start = monday.minusDays(14))
        // previous week: done Mon & Thu (target 2 met), this week Monday done.
        val prevMon = monday.minusDays(7)
        val l = logs(prevMon, prevMon.plusDays(3), monday)
        assertEquals(3, Streaks.current(h, l, monday))
    }

    @Test fun timesPerWeek_missedTargetBreaks() {
        val h = habit(type = RepeatType.TIMES_PER_WEEK, perWeek = 3, start = monday.minusDays(14))
        val prevMon = monday.minusDays(7)
        val l = logs(prevMon, prevMon.plusDays(3), monday)
        assertEquals(1, Streaks.current(h, l, monday))
    }

    @Test fun completionRate_overScheduledDaysOnly() {
        val h = habit(type = RepeatType.WEEKDAYS, weekdays = WORK_WEEKDAYS, start = monday)
        val l = logs(monday, monday.plusDays(1))
        // Mon..Sun: 5 scheduled, 2 done
        assertEquals(0.4f, Streaks.completionRate(h, l, monday, monday.plusDays(6)), 0.001f)
    }

    @Test fun total_countsCompletedOnly() {
        val h = habit(goal = 2)
        val l = logs(monday, count = 2) + logs(monday.minusDays(1), count = 1)
        assertEquals(1, Streaks.total(h, l))
    }
}

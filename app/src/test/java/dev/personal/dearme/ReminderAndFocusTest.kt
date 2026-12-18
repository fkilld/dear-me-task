package dev.personal.dearme

import dev.personal.dearme.data.FocusPhase
import dev.personal.dearme.data.FocusState
import dev.personal.dearme.data.Settings
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.RepeatType
import dev.personal.dearme.data.WORK_WEEKDAYS
import dev.personal.dearme.notify.FocusLogic
import dev.personal.dearme.notify.ReminderMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ReminderAndFocusTest {
    private val friday = LocalDate.of(2026, 12, 11)

    @Test fun parseTime() {
        assertEquals(LocalTime.of(8, 5), ReminderMath.parseTime("08:05"))
        assertNull(ReminderMath.parseTime("bad"))
    }

    @Test fun nextTrigger_laterToday() {
        val h = Habit(name = "x", startDate = friday.minusDays(5).toEpochDay())
        val now = LocalDateTime.of(friday, LocalTime.of(7, 0))
        assertEquals(LocalDateTime.of(friday, LocalTime.of(8, 0)), ReminderMath.nextTrigger(h, LocalTime.of(8, 0), now))
    }

    @Test fun nextTrigger_skipsWeekendForWeekdayHabit() {
        val h = Habit(name = "x", repeatType = RepeatType.WEEKDAYS, weekdays = WORK_WEEKDAYS, startDate = friday.minusDays(5).toEpochDay())
        val now = LocalDateTime.of(friday, LocalTime.of(9, 0))
        assertEquals(LocalDateTime.of(friday.plusDays(3), LocalTime.of(8, 0)), ReminderMath.nextTrigger(h, LocalTime.of(8, 0), now))
    }

    @Test fun nextTrigger_noneAfterOnceTaskPassed() {
        val h = Habit(name = "x", repeatType = RepeatType.ONCE, startDate = friday.toEpochDay())
        assertNull(ReminderMath.nextTrigger(h, LocalTime.of(8, 0), LocalDateTime.of(friday, LocalTime.of(9, 0))))
    }

    @Test fun nextDaily_rollsToTomorrow() {
        val now = LocalDateTime.of(friday, LocalTime.of(22, 0))
        assertEquals(LocalDateTime.of(friday.plusDays(1), LocalTime.of(21, 0)), ReminderMath.nextDaily(LocalTime.of(21, 0), now))
    }

    @Test fun focusCycle_longBreakAfterFourRounds() {
        var phase = FocusPhase.FOCUS
        var round = 1
        val seen = mutableListOf<FocusPhase>()
        repeat(8) {
            val (p, r) = FocusLogic.next(phase, round, 4)
            phase = p; round = r; seen += p
        }
        assertEquals(
            listOf(FocusPhase.SHORT_BREAK, FocusPhase.FOCUS, FocusPhase.SHORT_BREAK, FocusPhase.FOCUS,
                FocusPhase.SHORT_BREAK, FocusPhase.FOCUS, FocusPhase.LONG_BREAK, FocusPhase.FOCUS),
            seen,
        )
        assertEquals(1, round)
    }

    @Test fun duration_usesDefaultWhenIdle() {
        val s = Settings(focusMinutes = 25, shortBreakMinutes = 5)
        assertEquals(25 * 60_000L, FocusLogic.durationMs(FocusState(), s))
        assertEquals(5 * 60_000L, FocusLogic.durationMs(FocusState(phase = FocusPhase.SHORT_BREAK), s))
    }

    @Test fun duration_customOverridesDefault() {
        val s = Settings(focusMinutes = 25)
        assertEquals(50 * 60_000L + 30_000L, FocusLogic.durationMs(FocusState(customSeconds = 50 * 60 + 30), s))
        // A running custom session keeps its custom length even if settings change.
        val running = FocusState(endsAt = 1, phaseMinutes = 51, customSeconds = 50 * 60 + 30)
        assertEquals(50 * 60_000L + 30_000L, FocusLogic.durationMs(running, Settings(focusMinutes = 10)))
    }

    @Test fun duration_runningUsesStartedLength() {
        assertEquals(40 * 60_000L, FocusLogic.durationMs(FocusState(endsAt = 1, phaseMinutes = 40), Settings(focusMinutes = 25)))
    }

    @Test fun customLength_limitsPerPhase() {
        assertTrue(FocusLogic.isValidCustom(FocusPhase.FOCUS, 10))
        assertFalse(FocusLogic.isValidCustom(FocusPhase.FOCUS, 9))
        assertTrue(FocusLogic.isValidCustom(FocusPhase.FOCUS, 180 * 60))
        assertFalse(FocusLogic.isValidCustom(FocusPhase.FOCUS, 180 * 60 + 1))
        assertFalse(FocusLogic.isValidCustom(FocusPhase.SHORT_BREAK, 61 * 60))
        assertTrue(FocusLogic.isValidCustom(FocusPhase.LONG_BREAK, 90 * 60))
    }

    @Test fun recordedMinutes_roundAndNeverZero() {
        assertEquals(1, FocusLogic.minutesForSeconds(10))
        assertEquals(1, FocusLogic.minutesForSeconds(89))
        assertEquals(2, FocusLogic.minutesForSeconds(90))
        assertEquals(50, FocusLogic.minutesForSeconds(50 * 60))
    }

    @Test fun hours_addUpAcrossShortSessions() {
        // Four 45-minute sessions make three hours, credited as the total crosses each hour.
        val credited = (0 until 4).sumOf { FocusLogic.hoursEarned(it * 45, 45) }
        assertEquals(3, credited)
        assertEquals(0, FocusLogic.hoursEarned(0, 45))
        assertEquals(1, FocusLogic.hoursEarned(45, 45))
        assertEquals(2, FocusLogic.hoursEarned(0, 120))
    }
}

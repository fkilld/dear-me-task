package dev.personal.dearme.notify

import android.content.Context
import dev.personal.dearme.data.FocusPhase
import dev.personal.dearme.data.FocusSession
import dev.personal.dearme.data.FocusState
import dev.personal.dearme.data.Prefs
import dev.personal.dearme.data.Repository
import dev.personal.dearme.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object FocusLogic {
    /** Phase that follows [phase]. [round] counts focus sessions in the current cycle (1-based). */
    fun next(phase: FocusPhase, round: Int, roundsBeforeLong: Int): Pair<FocusPhase, Int> = when (phase) {
        FocusPhase.FOCUS -> if (round % roundsBeforeLong.coerceAtLeast(1) == 0) FocusPhase.LONG_BREAK to round else FocusPhase.SHORT_BREAK to round
        FocusPhase.SHORT_BREAK -> FocusPhase.FOCUS to round + 1
        FocusPhase.LONG_BREAK -> FocusPhase.FOCUS to 1
    }

    fun minutesFor(phase: FocusPhase, s: Settings) = when (phase) {
        FocusPhase.FOCUS -> s.focusMinutes
        FocusPhase.SHORT_BREAK -> s.shortBreakMinutes
        FocusPhase.LONG_BREAK -> s.longBreakMinutes
    }

    /** Longest length allowed for each phase, matching the ranges in the timer settings. */
    fun maxMinutesFor(phase: FocusPhase) = when (phase) {
        FocusPhase.FOCUS -> 180
        FocusPhase.SHORT_BREAK -> 60
        FocusPhase.LONG_BREAK -> 90
    }

    const val MIN_CUSTOM_SECONDS = 10

    /** Whether [seconds] is an allowed one-off length for [phase]. */
    fun isValidCustom(phase: FocusPhase, seconds: Int) = seconds in MIN_CUSTOM_SECONDS..maxMinutesFor(phase) * 60

    /** Full length of the current phase in millis: the one-off length if set, else the started or default length. */
    fun durationMs(f: FocusState, s: Settings): Long = when {
        f.customSeconds > 0 -> f.customSeconds * 1000L
        f.isIdle -> minutesFor(f.phase, s) * 60_000L
        else -> f.phaseMinutes * 60_000L
    }

    /** Whole minutes to record for a session of [seconds], never less than 1. */
    fun minutesForSeconds(seconds: Int) = ((seconds + 30) / 60).coerceAtLeast(1)

    /** Hours to credit to an hours-goal habit when [addedMinutes] are focused after [priorMinutes] today. */
    fun hoursEarned(priorMinutes: Int, addedMinutes: Int): Int {
        val prior = priorMinutes.coerceAtLeast(0)
        return (prior + addedMinutes.coerceAtLeast(0)) / 60 - prior / 60
    }
}

class FocusController(
    private val context: Context,
    private val prefs: Prefs,
    private val repository: Repository,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    val state get() = prefs.focus

    private fun title(f: FocusState) = when (f.phase) {
        FocusPhase.FOCUS -> "🍅 Focus" + if (f.label.isNotBlank()) ": ${f.label}" else ""
        FocusPhase.SHORT_BREAK -> "☕ Short break"
        FocusPhase.LONG_BREAK -> "🌴 Long break"
    }

    fun selectTask(habitId: Long, label: String) {
        val f = prefs.focus.value
        prefs.setFocus(f.copy(habitId = habitId, label = label))
    }

    fun setPhase(phase: FocusPhase) {
        val f = prefs.focus.value
        if (!f.isIdle) return
        prefs.setFocus(f.copy(phase = phase, phaseMinutes = FocusLogic.minutesFor(phase, prefs.settings.value), customSeconds = 0))
    }

    /**
     * Set the length of the current (idle) phase to [seconds]. With [saveAsDefault] the length, which must then be
     * whole minutes, becomes the default for this phase; otherwise it applies to this one session only.
     */
    fun setCustomDuration(seconds: Int, saveAsDefault: Boolean) {
        val f = prefs.focus.value
        if (!f.isIdle || !FocusLogic.isValidCustom(f.phase, seconds)) return
        if (saveAsDefault && seconds % 60 == 0) {
            val minutes = seconds / 60
            prefs.update {
                when (f.phase) {
                    FocusPhase.FOCUS -> it.copy(focusMinutes = minutes)
                    FocusPhase.SHORT_BREAK -> it.copy(shortBreakMinutes = minutes)
                    FocusPhase.LONG_BREAK -> it.copy(longBreakMinutes = minutes)
                }
            }
            prefs.setFocus(f.copy(phaseMinutes = minutes, customSeconds = 0))
        } else {
            val isDefault = seconds == FocusLogic.minutesFor(f.phase, prefs.settings.value) * 60
            prefs.setFocus(f.copy(customSeconds = if (isDefault) 0 else seconds))
        }
    }

    /** Drop a one-off length and go back to the default for the current (idle) phase. */
    fun clearCustomDuration() {
        val f = prefs.focus.value
        if (f.isIdle) prefs.setFocus(f.copy(customSeconds = 0))
    }

    fun start() {
        val f = prefs.focus.value
        val s = prefs.settings.value
        val minutes = when {
            f.customSeconds > 0 -> FocusLogic.minutesForSeconds(f.customSeconds)
            f.isIdle -> FocusLogic.minutesFor(f.phase, s)
            else -> f.phaseMinutes
        }
        val now = System.currentTimeMillis()
        val remaining = if (f.isPaused) f.pausedRemaining else FocusLogic.durationMs(f, s)
        val next = f.copy(endsAt = now + remaining, pausedRemaining = 0, phaseMinutes = minutes, startedAt = if (f.isPaused) f.startedAt else now)
        prefs.setFocus(next)
        context.applicationContext.let { ctx ->
            ReminderScheduler(ctx, prefs).scheduleFocusEnd(next.endsAt)
            Notifier.showFocusOngoing(ctx, title(next), next.endsAt, null)
        }
    }

    fun pause() {
        val f = prefs.focus.value
        if (!f.isRunning) return
        val remaining = (f.endsAt - System.currentTimeMillis()).coerceAtLeast(1000)
        prefs.setFocus(f.copy(endsAt = 0, pausedRemaining = remaining))
        ReminderScheduler(context, prefs).cancelFocusEnd()
        Notifier.showFocusOngoing(context, title(f), 0, "Paused — ${remaining / 60_000}:${"%02d".format(remaining / 1000 % 60)} left")
    }

    /** Stop and return to an idle focus phase without recording anything. A one-off focus length is kept. */
    fun reset() {
        val f = prefs.focus.value
        prefs.setFocus(
            FocusState(
                habitId = f.habitId, label = f.label, phaseMinutes = prefs.settings.value.focusMinutes,
                customSeconds = if (f.phase == FocusPhase.FOCUS) f.customSeconds else 0,
            ),
        )
        ReminderScheduler(context, prefs).cancelFocusEnd()
        Notifier.cancel(context, Notifier.FOCUS_NOTIFICATION_ID)
    }

    /** Jump to the next phase without waiting (a skipped focus phase is not recorded). */
    fun skip() {
        val f = prefs.focus.value
        val (phase, round) = FocusLogic.next(f.phase, f.round, prefs.settings.value.roundsBeforeLongBreak)
        prefs.setFocus(f.copy(phase = phase, round = round, endsAt = 0, pausedRemaining = 0, phaseMinutes = FocusLogic.minutesFor(phase, prefs.settings.value), customSeconds = 0))
        ReminderScheduler(context, prefs).cancelFocusEnd()
        Notifier.cancel(context, Notifier.FOCUS_NOTIFICATION_ID)
    }

    /** Called when the alarm fires or the screen notices the time is up. Safe to call twice. */
    suspend fun onPhaseEnd() = mutex.withLock {
        prefs.reload()
        val f = prefs.focus.value
        if (!f.isRunning || System.currentTimeMillis() < f.endsAt - 1500) return@withLock
        val s = prefs.settings.value
        val (phase, round) = FocusLogic.next(f.phase, f.round, s.roundsBeforeLongBreak)
        prefs.setFocus(f.copy(phase = phase, round = round, endsAt = 0, pausedRemaining = 0, phaseMinutes = FocusLogic.minutesFor(phase, s), customSeconds = 0))
        if (f.phase == FocusPhase.FOCUS) {
            repository.recordFocus(
                FocusSession(habitId = f.habitId.takeIf { it > 0 }, label = f.label, startedAt = f.startedAt, minutes = f.phaseMinutes),
            )
            Notifier.showFocusAlert(context, "Focus session complete 🎉", "Great work! Time for a ${phase.label.lowercase()}.")
        } else {
            Notifier.showFocusAlert(context, "Break's over ⏰", "Ready for focus round $round?")
        }
    }

    fun checkElapsed() {
        val f = prefs.focus.value
        if (f.isRunning && System.currentTimeMillis() >= f.endsAt) scope.launch { onPhaseEnd() }
    }

    fun restoreAlarm() {
        val f = prefs.focus.value
        if (f.isRunning) {
            if (System.currentTimeMillis() >= f.endsAt) scope.launch { onPhaseEnd() }
            else ReminderScheduler(context, prefs).scheduleFocusEnd(f.endsAt)
        }
    }
}

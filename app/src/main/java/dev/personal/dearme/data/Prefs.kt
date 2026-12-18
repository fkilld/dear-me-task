package dev.personal.dearme.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class FocusPhase(val label: String) { FOCUS("Focus"), SHORT_BREAK("Short break"), LONG_BREAK("Long break") }

data class Settings(
    val userName: String = "",
    val onboarded: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val weekStartsSunday: Boolean = false,
    val morningReminder: Boolean = true,
    val morningTime: String = "08:00",
    val eveningReminder: Boolean = true,
    val eveningTime: String = "21:00",
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val roundsBeforeLongBreak: Int = 4,
    val hideCompleted: Boolean = false,
    val celebrate: Boolean = true,
    val goals: Set<String> = emptySet(),
)

/** Persisted state of the Pomodoro timer so it survives the app being closed. */
data class FocusState(
    val phase: FocusPhase = FocusPhase.FOCUS,
    /** Wall-clock millis when the running phase ends; 0 when not running. */
    val endsAt: Long = 0,
    /** Remaining millis while paused; 0 when not paused. */
    val pausedRemaining: Long = 0,
    val round: Int = 1,
    val habitId: Long = 0,
    val label: String = "",
    val phaseMinutes: Int = 25,
    val startedAt: Long = 0,
    /** One-off length in seconds for the current phase, set by tapping the time; 0 = use the default from settings. */
    val customSeconds: Int = 0,
) {
    val isRunning get() = endsAt > 0
    val isPaused get() = pausedRemaining > 0
    val isIdle get() = !isRunning && !isPaused
}

class Prefs(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("dearme_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _focus = MutableStateFlow(readFocus())
    val focus: StateFlow<FocusState> = _focus.asStateFlow()

    private fun readSettings() = Settings(
        userName = sp.getString("userName", "") ?: "",
        onboarded = sp.getBoolean("onboarded", false),
        theme = runCatching { ThemeMode.valueOf(sp.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM),
        weekStartsSunday = sp.getBoolean("weekStartsSunday", false),
        morningReminder = sp.getBoolean("morningReminder", true),
        morningTime = sp.getString("morningTime", "08:00") ?: "08:00",
        eveningReminder = sp.getBoolean("eveningReminder", true),
        eveningTime = sp.getString("eveningTime", "21:00") ?: "21:00",
        focusMinutes = sp.getInt("focusMinutes", 25),
        shortBreakMinutes = sp.getInt("shortBreakMinutes", 5),
        longBreakMinutes = sp.getInt("longBreakMinutes", 15),
        roundsBeforeLongBreak = sp.getInt("roundsBeforeLongBreak", 4),
        hideCompleted = sp.getBoolean("hideCompleted", false),
        celebrate = sp.getBoolean("celebrate", true),
        goals = sp.getStringSet("goals", emptySet()) ?: emptySet(),
    )

    fun update(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        sp.edit()
            .putString("userName", s.userName)
            .putBoolean("onboarded", s.onboarded)
            .putString("theme", s.theme.name)
            .putBoolean("weekStartsSunday", s.weekStartsSunday)
            .putBoolean("morningReminder", s.morningReminder)
            .putString("morningTime", s.morningTime)
            .putBoolean("eveningReminder", s.eveningReminder)
            .putString("eveningTime", s.eveningTime)
            .putInt("focusMinutes", s.focusMinutes)
            .putInt("shortBreakMinutes", s.shortBreakMinutes)
            .putInt("longBreakMinutes", s.longBreakMinutes)
            .putInt("roundsBeforeLongBreak", s.roundsBeforeLongBreak)
            .putBoolean("hideCompleted", s.hideCompleted)
            .putBoolean("celebrate", s.celebrate)
            .putStringSet("goals", s.goals)
            .commit()
        _settings.value = s
    }

    private fun readFocus() = FocusState(
        phase = runCatching { FocusPhase.valueOf(sp.getString("f_phase", "FOCUS")!!) }.getOrDefault(FocusPhase.FOCUS),
        endsAt = sp.getLong("f_endsAt", 0),
        pausedRemaining = sp.getLong("f_paused", 0),
        round = sp.getInt("f_round", 1),
        habitId = sp.getLong("f_habit", 0),
        label = sp.getString("f_label", "") ?: "",
        phaseMinutes = sp.getInt("f_minutes", 25),
        startedAt = sp.getLong("f_startedAt", 0),
        customSeconds = sp.getInt("f_custom", 0),
    )

    fun setFocus(f: FocusState) {
        sp.edit()
            .putString("f_phase", f.phase.name)
            .putLong("f_endsAt", f.endsAt)
            .putLong("f_paused", f.pausedRemaining)
            .putInt("f_round", f.round)
            .putLong("f_habit", f.habitId)
            .putString("f_label", f.label)
            .putInt("f_minutes", f.phaseMinutes)
            .putLong("f_startedAt", f.startedAt)
            .putInt("f_custom", f.customSeconds)
            .commit()
        _focus.value = f
    }

    /** Re-read from disk (e.g. after a broadcast receiver changed state in another component). */
    fun reload() {
        _settings.value = readSettings()
        _focus.value = readFocus()
    }
}

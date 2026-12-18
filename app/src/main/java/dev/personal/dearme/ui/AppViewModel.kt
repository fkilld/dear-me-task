package dev.personal.dearme.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.personal.dearme.AppGraph
import dev.personal.dearme.content.HabitIdea
import dev.personal.dearme.content.Routine
import dev.personal.dearme.data.FocusPhase
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.data.JournalEntry
import dev.personal.dearme.data.Settings
import dev.personal.dearme.data.Subtask
import dev.personal.dearme.data.TimeOfDay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(val graph: AppGraph) : ViewModel() {
    private val repo = graph.repository

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val habits: StateFlow<List<Habit>> = repo.habits.state(emptyList())
    val subtasks: StateFlow<Map<Long, List<Subtask>>> = repo.subtasks.map { l -> l.groupBy { it.habitId } }.state(emptyMap())
    /** habitId -> (epochDay -> log) */
    val logs: StateFlow<Map<Long, Map<Long, HabitLog>>> =
        repo.logs.map { l -> l.groupBy { it.habitId }.mapValues { e -> e.value.associateBy { it.epochDay } } }.state(emptyMap())
    val journal: StateFlow<List<JournalEntry>> = repo.journal.state(emptyList())
    val focusSessions = repo.focusSessions.state(emptyList())
    val settings: StateFlow<Settings> = graph.prefs.settings
    val focus = graph.prefs.focus

    var loaded = false
        private set

    init {
        viewModelScope.launch { repo.habits.collect { loaded = true } }
    }

    fun updateSettings(t: (Settings) -> Settings) {
        val before = settings.value
        graph.prefs.update(t)
        val after = settings.value
        if (before.morningReminder != after.morningReminder || before.morningTime != after.morningTime ||
            before.eveningReminder != after.eveningReminder || before.eveningTime != after.eveningTime
        ) graph.reminders.scheduleDaily()
    }

    fun toggleDone(h: Habit, date: LocalDate) = viewModelScope.launch { repo.toggleDone(h, date) }
    fun addProgress(h: Habit, date: LocalDate, delta: Int) = viewModelScope.launch { repo.addProgress(h, date, delta) }
    fun setProgress(h: Habit, date: LocalDate, count: Int) = viewModelScope.launch { repo.setProgress(h, date, count) }
    fun toggleSkip(h: Habit, date: LocalDate) = viewModelScope.launch { repo.toggleSkip(h, date) }
    fun toggleSubtask(h: Habit, date: LocalDate, id: Long) = viewModelScope.launch { repo.toggleSubtask(h, date, id) }

    fun saveHabit(h: Habit, subtasks: List<String>, done: (Long) -> Unit = {}) = viewModelScope.launch { done(repo.saveHabit(h, subtasks)) }
    fun deleteHabit(h: Habit) = viewModelScope.launch { repo.deleteHabit(h) }
    fun setArchived(h: Habit, archived: Boolean) = viewModelScope.launch { repo.setArchived(h, archived) }
    fun reorder(ids: List<Long>) = viewModelScope.launch { repo.reorder(ids) }
    fun applyTodayOrder(ids: List<Long>, sections: Map<Long, TimeOfDay>) = viewModelScope.launch { repo.applyTodayOrder(ids, sections) }
    fun addRoutine(r: Routine, ideas: List<HabitIdea>) = viewModelScope.launch { repo.addRoutine(r, ideas) }
    fun addRoutines(rs: List<Routine>) = viewModelScope.launch { rs.forEach { repo.addRoutine(it) } }

    fun saveJournal(e: JournalEntry) = viewModelScope.launch { repo.saveJournal(e) }
    fun deleteJournal(day: Long) = viewModelScope.launch { repo.deleteJournal(day) }

    // Focus timer
    fun focusSelect(habitId: Long, label: String) = graph.focus.selectTask(habitId, label)
    fun focusPhase(p: FocusPhase) = graph.focus.setPhase(p)
    fun focusSetDuration(seconds: Int, saveAsDefault: Boolean) = graph.focus.setCustomDuration(seconds, saveAsDefault)
    fun focusClearDuration() = graph.focus.clearCustomDuration()
    fun focusStart() = graph.focus.start()
    fun focusPause() = graph.focus.pause()
    fun focusReset() = graph.focus.reset()
    fun focusSkip() = graph.focus.skip()
    fun focusTick() = graph.focus.checkElapsed()

    suspend fun exportJson() = repo.exportJson()
    suspend fun importJson(json: String) = repo.importJson(json)
    fun eraseAll() = viewModelScope.launch { repo.eraseAll() }

    class Factory(private val graph: AppGraph) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(graph) as T
    }
}

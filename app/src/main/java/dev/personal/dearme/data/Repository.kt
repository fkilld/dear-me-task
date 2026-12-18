package dev.personal.dearme.data

import androidx.room.withTransaction
import dev.personal.dearme.content.HabitIdea
import dev.personal.dearme.content.Routine
import dev.personal.dearme.domain.Reorder
import dev.personal.dearme.domain.Schedule
import dev.personal.dearme.notify.FocusLogic
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

/** Side effects the app wires in (reminders, widget). Kept as an interface so tests can stub it. */
interface RepoEffects {
    suspend fun habitsChanged() {}
    suspend fun progressChanged() {}
}

class Repository(private val db: AppDatabase, private val effects: RepoEffects = object : RepoEffects {}) {
    private val habitDao = db.habits()
    private val subtaskDao = db.subtasks()
    private val logDao = db.logs()
    private val journalDao = db.journal()
    private val focusDao = db.focus()

    val habits: Flow<List<Habit>> = habitDao.observeAll()
    val subtasks: Flow<List<Subtask>> = subtaskDao.observeAll()
    val logs: Flow<List<HabitLog>> = logDao.observeAll()
    val journal: Flow<List<JournalEntry>> = journalDao.observeAll()
    val focusSessions: Flow<List<FocusSession>> = focusDao.observeAll()

    fun habit(id: Long) = habitDao.observe(id)
    fun logsFor(id: Long) = logDao.observeFor(id)
    suspend fun getHabit(id: Long) = habitDao.get(id)
    suspend fun allHabits() = habitDao.getAll()
    suspend fun subtasksFor(id: Long) = subtaskDao.forHabit(id)
    suspend fun logsForDay(day: LocalDate) = logDao.forDay(day.toEpochDay())
    suspend fun journalFor(day: LocalDate) = journalDao.get(day.toEpochDay())

    /** Insert or update a habit and replace its subtasks. Returns the habit id. */
    suspend fun saveHabit(habit: Habit, subtaskTitles: List<String>): Long {
        val id = db.withTransaction {
            val id = if (habit.id == 0L) {
                habitDao.insert(habit.copy(sortOrder = habitDao.maxOrder() + 1))
            } else {
                habitDao.update(habit); habit.id
            }
            subtaskDao.deleteForHabit(id)
            subtaskDao.insertAll(subtaskTitles.filter { it.isNotBlank() }.mapIndexed { i, t -> Subtask(habitId = id, title = t.trim(), sortOrder = i) })
            id
        }
        effects.habitsChanged()
        return id
    }

    suspend fun deleteHabit(habit: Habit) {
        habitDao.delete(habit)
        effects.habitsChanged()
    }

    suspend fun setArchived(habit: Habit, archived: Boolean) {
        habitDao.update(habit.copy(archived = archived))
        effects.habitsChanged()
    }

    suspend fun reorder(idsInOrder: List<Long>) {
        db.withTransaction { idsInOrder.forEachIndexed { i, id -> habitDao.setOrder(id, i) } }
        effects.habitsChanged()
    }

    /**
     * Save a drag and drop on the Today screen: [shownInOrder] are the habits shown that day in their new order, and
     * [sections] the time of day each one was dropped under. Habits not shown that day keep their places.
     */
    suspend fun applyTodayOrder(shownInOrder: List<Long>, sections: Map<Long, TimeOfDay>) {
        db.withTransaction {
            val all = habitDao.getAll()
            all.forEach { h -> sections[h.id]?.let { tod -> if (tod != h.timeOfDay) habitDao.update(h.copy(timeOfDay = tod)) } }
            Reorder.merge(all.map { it.id }, shownInOrder).forEachIndexed { i, id -> habitDao.setOrder(id, i) }
        }
        effects.habitsChanged()
    }

    suspend fun addIdea(idea: HabitIdea, start: LocalDate = LocalDate.now(), routineId: String? = null, category: String = "Custom"): Long =
        saveHabit(ideaToHabit(idea, start, routineId, category), idea.subtasks)

    suspend fun addRoutine(routine: Routine, ideas: List<HabitIdea> = routine.habits, start: LocalDate = LocalDate.now()): List<Long> =
        ideas.map { addIdea(it, start, routine.id, routine.category) }

    private suspend fun writeLog(habitId: Long, date: LocalDate, transform: (HabitLog) -> HabitLog) {
        val day = date.toEpochDay()
        val current = logDao.get(habitId, day) ?: HabitLog(habitId, day)
        val next = transform(current).copy(updatedAt = System.currentTimeMillis())
        if (next.count <= 0 && !next.skipped && next.doneSubtasks.isEmpty()) logDao.delete(habitId, day) else logDao.upsert(next)
        effects.progressChanged()
    }

    /** Tap on a habit card: complete it fully, or reset it if already complete. */
    suspend fun toggleDone(habit: Habit, date: LocalDate) {
        val goal = habit.goalCount.coerceAtLeast(1)
        val subs = subtaskDao.forHabit(habit.id)
        writeLog(habit.id, date) { log ->
            if (Schedule.isCompleted(habit, log)) log.copy(count = 0, skipped = false, doneSubtasks = "")
            else log.copy(count = goal, skipped = false, doneSubtasks = subs.joinToString(",") { it.id.toString() })
        }
    }

    /** Add [delta] units of progress (can be negative), clamped to 0..goal*10. */
    suspend fun addProgress(habit: Habit, date: LocalDate, delta: Int) {
        writeLog(habit.id, date) { log ->
            log.copy(count = (log.count + delta).coerceIn(0, habit.goalCount.coerceAtLeast(1) * 10), skipped = false)
        }
    }

    suspend fun setProgress(habit: Habit, date: LocalDate, count: Int) {
        writeLog(habit.id, date) { it.copy(count = count.coerceAtLeast(0), skipped = false) }
    }

    suspend fun toggleSkip(habit: Habit, date: LocalDate) {
        writeLog(habit.id, date) { log -> if (log.skipped) log.copy(skipped = false) else log.copy(skipped = true, count = 0, doneSubtasks = "") }
    }

    /** Tick a subtask; when every subtask is ticked the habit is completed automatically. */
    suspend fun toggleSubtask(habit: Habit, date: LocalDate, subtaskId: Long) {
        val all = subtaskDao.forHabit(habit.id).map { it.id }.toSet()
        writeLog(habit.id, date) { log ->
            val done = log.doneSubtaskIds.toMutableSet()
            if (!done.add(subtaskId)) done.remove(subtaskId)
            val allDone = all.isNotEmpty() && done.containsAll(all)
            val goal = habit.goalCount.coerceAtLeast(1)
            val count = when {
                allDone -> maxOf(log.count, goal)
                log.count >= goal -> goal - 1
                else -> log.count
            }.coerceAtLeast(0)
            log.copy(doneSubtasks = done.joinToString(","), count = count, skipped = false)
        }
    }

    suspend fun saveJournal(entry: JournalEntry) {
        if (entry.mood == 0 && entry.text.isBlank() && entry.feelings.isBlank() && entry.reasons.isBlank() && entry.gratitude.isBlank()) {
            journalDao.delete(entry.epochDay)
        } else {
            journalDao.upsert(entry.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteJournal(day: Long) = journalDao.delete(day)

    /** Record a finished focus session; credits a linked habit measured in pomodoros, minutes or hours. */
    suspend fun recordFocus(session: FocusSession) {
        val habitId = session.habitId
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        // Minutes already focused on this habit today, read before this session is saved, so hours add up across sessions.
        val priorMinutes = if (habitId == null) 0 else focusDao.minutesForHabit(
            habitId, today.atStartOfDay(zone).toInstant().toEpochMilli(), today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
        )
        focusDao.insert(session)
        if (habitId == null) return
        val habit = habitDao.get(habitId) ?: return
        when (habit.goalUnit.lowercase()) {
            "pomodoros", "pomodoro", "sessions" -> addProgress(habit, today, 1)
            "minutes", "min" -> addProgress(habit, today, session.minutes)
            "hours", "hour", "hr", "hrs" -> FocusLogic.hoursEarned(priorMinutes, session.minutes).let { if (it > 0) addProgress(habit, today, it) }
            else -> if (habit.goalCount <= 1) {
                if (!Schedule.isCompleted(habit, logDao.get(habit.id, today.toEpochDay()))) toggleDone(habit, today)
            }
        }
    }

    suspend fun exportJson(): String = Backup.toJson(
        habitDao.getAll(), subtaskDao.getAll(), logDao.getAll(), journalDao.getAll(), focusDao.getAll(),
    )

    suspend fun importJson(json: String) {
        val data = Backup.fromJson(json)
        db.withTransaction {
            wipe()
            habitDao.insertAll(data.habits)
            subtaskDao.insertAll(data.subtasks)
            logDao.insertAll(data.logs)
            journalDao.insertAll(data.journal)
            focusDao.insertAll(data.focus)
        }
        effects.habitsChanged()
        effects.progressChanged()
    }

    /** Habits cascade to subtasks and logs. */
    private suspend fun wipe() {
        habitDao.deleteAll()
        journalDao.deleteAll()
        focusDao.deleteAll()
    }

    suspend fun eraseAll() {
        db.withTransaction { wipe() }
        effects.habitsChanged()
        effects.progressChanged()
    }

    companion object {
        fun ideaToHabit(idea: HabitIdea, start: LocalDate, routineId: String? = null, category: String = "Custom") = Habit(
            name = idea.name,
            emoji = idea.emoji,
            colorIndex = idea.color,
            category = category,
            timeOfDay = idea.time,
            repeatType = idea.repeat,
            weekdays = idea.weekdays,
            timesPerWeek = idea.timesPerWeek,
            goalCount = idea.goal,
            goalUnit = idea.unit,
            startDate = start.toEpochDay(),
            routineId = routineId,
        )
    }
}

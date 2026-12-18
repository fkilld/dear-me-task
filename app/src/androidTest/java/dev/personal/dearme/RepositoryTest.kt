package dev.personal.dearme

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.personal.dearme.content.Catalog
import dev.personal.dearme.data.AppDatabase
import dev.personal.dearme.data.FocusSession
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.JournalEntry
import dev.personal.dearme.data.Repository
import dev.personal.dearme.domain.Schedule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: Repository
    private val today = LocalDate.now()

    @Before fun setUp() {
        db = AppDatabase.build(ApplicationProvider.getApplicationContext(), inMemory = true)
        repo = Repository(db)
    }

    @After fun tearDown() = db.close()

    private suspend fun log(h: Habit) = repo.logsForDay(today).firstOrNull { it.habitId == h.id }

    @Test fun toggleDone_completesAndResets() = runTest {
        val id = repo.saveHabit(Habit(name = "Read"), emptyList())
        val h = repo.getHabit(id)!!
        repo.toggleDone(h, today)
        assertTrue(Schedule.isCompleted(h, log(h)))
        repo.toggleDone(h, today)
        assertNull(log(h))
    }

    @Test fun addProgress_reachesGoal() = runTest {
        val id = repo.saveHabit(Habit(name = "Water", goalCount = 3, goalUnit = "glasses"), emptyList())
        val h = repo.getHabit(id)!!
        repo.addProgress(h, today, 1); repo.addProgress(h, today, 1)
        assertFalse(Schedule.isCompleted(h, log(h)))
        repo.addProgress(h, today, 1)
        assertTrue(Schedule.isCompleted(h, log(h)))
        repo.addProgress(h, today, -5)
        assertNull(log(h))
    }

    @Test fun subtasks_allTickedCompletesHabit() = runTest {
        val id = repo.saveHabit(Habit(name = "Workout"), listOf("Squats", "Push-ups"))
        val h = repo.getHabit(id)!!
        val subs = repo.subtasksFor(id)
        assertEquals(listOf("Squats", "Push-ups"), subs.map { it.title })
        repo.toggleSubtask(h, today, subs[0].id)
        assertFalse(Schedule.isCompleted(h, log(h)))
        repo.toggleSubtask(h, today, subs[1].id)
        assertTrue(Schedule.isCompleted(h, log(h)))
        repo.toggleSubtask(h, today, subs[1].id)
        assertFalse(Schedule.isCompleted(h, log(h)))
    }

    @Test fun skip_marksSkippedAndClearsProgress() = runTest {
        val id = repo.saveHabit(Habit(name = "Run"), emptyList())
        val h = repo.getHabit(id)!!
        repo.toggleDone(h, today)
        repo.toggleSkip(h, today)
        assertTrue(log(h)!!.skipped)
        assertFalse(Schedule.isCompleted(h, log(h)))
    }

    @Test fun addRoutine_addsAllHabitsWithSubtasks() = runTest {
        val r = Catalog.routines.first { it.id == "beginner-strength" }
        repo.addRoutine(r)
        val habits = repo.allHabits()
        assertEquals(r.habits.size, habits.size)
        assertTrue(habits.all { it.routineId == r.id })
        val workout = habits.first { it.name == "Full-body workout" }
        assertEquals(4, repo.subtasksFor(workout.id).size)
    }

    @Test fun deleteHabit_cascadesLogs() = runTest {
        val id = repo.saveHabit(Habit(name = "Temp"), listOf("a"))
        val h = repo.getHabit(id)!!
        repo.toggleDone(h, today)
        repo.deleteHabit(h)
        assertTrue(repo.logs.first().isEmpty())
        assertTrue(repo.subtasks.first().isEmpty())
    }

    @Test fun focusSession_creditsPomodoroHabit() = runTest {
        val id = repo.saveHabit(Habit(name = "Study", goalCount = 2, goalUnit = "pomodoros"), emptyList())
        repo.recordFocus(FocusSession(habitId = id, startedAt = 1, minutes = 25))
        assertEquals(1, log(repo.getHabit(id)!!)!!.count)
        assertEquals(1, repo.focusSessions.first().size)
    }

    @Test fun exportImport_restoresEverything() = runTest {
        val id = repo.saveHabit(Habit(name = "Meditate", reminders = "07:30"), listOf("Breathe"))
        repo.toggleDone(repo.getHabit(id)!!, today)
        repo.saveJournal(JournalEntry(today.toEpochDay(), mood = 5, text = "Lovely"))
        val json = repo.exportJson()
        repo.eraseAll()
        assertTrue(repo.allHabits().isEmpty())
        repo.importJson(json)
        assertEquals("Meditate", repo.allHabits().single().name)
        assertEquals(1, repo.logs.first().size)
        assertEquals("Lovely", repo.journalFor(today)!!.text)
        assertEquals("Breathe", repo.subtasksFor(id).single().title)
    }

    @Test fun emptyJournalEntryIsDeleted() = runTest {
        repo.saveJournal(JournalEntry(today.toEpochDay(), mood = 3))
        assertEquals(3, repo.journalFor(today)!!.mood)
        repo.saveJournal(JournalEntry(today.toEpochDay()))
        assertNull(repo.journalFor(today))
    }
}

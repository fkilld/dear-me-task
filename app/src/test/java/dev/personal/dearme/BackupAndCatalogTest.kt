package dev.personal.dearme

import dev.personal.dearme.content.Catalog
import dev.personal.dearme.data.Backup
import dev.personal.dearme.data.FocusSession
import dev.personal.dearme.data.Habit
import dev.personal.dearme.data.HabitLog
import dev.personal.dearme.data.JournalEntry
import dev.personal.dearme.data.RepeatType
import dev.personal.dearme.data.Subtask
import dev.personal.dearme.data.TimeOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupAndCatalogTest {

    @Test fun backup_roundTripsEverything() {
        val habits = listOf(
            Habit(id = 3, name = "Drink water", emoji = "💧", goalCount = 8, goalUnit = "glasses", timeOfDay = TimeOfDay.MORNING,
                repeatType = RepeatType.WEEKDAYS, weekdays = 0b0011111, reminders = "08:00,14:00", startDate = 20000, endDate = 20100,
                routineId = "hydration", createdAt = 1),
            Habit(id = 4, name = "Task", repeatType = RepeatType.ONCE, startDate = 20001, createdAt = 2),
        )
        val subs = listOf(Subtask(7, 3, "Glass 1", 0))
        val logs = listOf(HabitLog(3, 20005, 5, false, "7", 9))
        val journal = listOf(JournalEntry(20005, 4, "😊 Happy", "💼 Work", "Nice day", "Sun", 10))
        val focus = listOf(FocusSession(1, 3, "Study", 123, 25, true), FocusSession(2, null, "", 456, 5, false))

        val back = Backup.fromJson(Backup.toJson(habits, subs, logs, journal, focus))

        assertEquals(habits, back.habits)
        assertEquals(subs, back.subtasks)
        assertEquals(logs, back.logs)
        assertEquals(journal, back.journal)
        assertEquals(focus, back.focus)
    }

    @Test(expected = IllegalArgumentException::class)
    fun backup_rejectsForeignJson() {
        Backup.fromJson("""{"hello":1}""")
    }

    @Test fun catalog_hasContentForEveryArea() {
        assertTrue(Catalog.ideaCategories.size >= 6)
        assertTrue(Catalog.routines.size >= 12)
        assertTrue(Catalog.routines.all { it.habits.isNotEmpty() && it.article.isNotEmpty() })
        assertEquals(Catalog.routines.size, Catalog.routines.map { it.id }.toSet().size)
        assertTrue(Catalog.articles.isNotEmpty())
        assertEquals(5, Catalog.moods.size)
    }

    @Test fun recommend_matchesQuizGoals() {
        val recs = Catalog.recommend(mapOf("goals" to setOf("home")))
        assertTrue(recs.isNotEmpty())
        assertTrue(recs.all { "home" in it.tags })
    }
}

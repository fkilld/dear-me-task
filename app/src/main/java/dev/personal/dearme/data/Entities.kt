package dev.personal.dearme.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

enum class TimeOfDay(val label: String, val emoji: String) {
    MORNING("Morning", "🌅"),
    AFTERNOON("Afternoon", "☀️"),
    EVENING("Evening", "🌙"),
    ANYTIME("Anytime", "⏳"),
}

enum class RepeatType(val label: String) {
    DAILY("Every day"),
    WEEKDAYS("Specific days"),
    TIMES_PER_WEEK("Times per week"),
    EVERY_N_DAYS("Every few days"),
    MONTH_DAYS("Days of month"),
    ONCE("Once (to-do)"),
}

/** Weekday bitmask: bit 0 = Monday … bit 6 = Sunday. */
const val ALL_WEEKDAYS = 0b1111111
const val WORK_WEEKDAYS = 0b0011111
const val WEEKEND_DAYS = 0b1100000

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "✨",
    val colorIndex: Int = 0,
    val category: String = "Custom",
    val timeOfDay: TimeOfDay = TimeOfDay.ANYTIME,
    val repeatType: RepeatType = RepeatType.DAILY,
    val weekdays: Int = ALL_WEEKDAYS,
    val timesPerWeek: Int = 3,
    val intervalDays: Int = 2,
    /** Comma separated days of month, e.g. "1,15". */
    val monthDays: String = "",
    val goalCount: Int = 1,
    val goalUnit: String = "times",
    /** Comma separated reminder times "HH:mm". */
    val reminders: String = "",
    /** Epoch day the habit starts on. */
    val startDate: Long = LocalDate.now().toEpochDay(),
    val endDate: Long? = null,
    val notes: String = "",
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    val routineId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val reminderList: List<String> get() = reminders.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    val monthDayList: List<Int> get() = monthDays.split(',').mapNotNull { it.trim().toIntOrNull() }
    val isTask: Boolean get() = repeatType == RepeatType.ONCE
}

@Entity(
    tableName = "subtasks",
    foreignKeys = [ForeignKey(entity = Habit::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId")],
)
data class Subtask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val title: String,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [ForeignKey(entity = Habit::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("epochDay")],
)
data class HabitLog(
    val habitId: Long,
    val epochDay: Long,
    val count: Int = 0,
    val skipped: Boolean = false,
    /** Comma separated ids of subtasks ticked that day. */
    val doneSubtasks: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val doneSubtaskIds: Set<Long> get() = doneSubtasks.split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()
}

@Entity(tableName = "journal")
data class JournalEntry(
    @PrimaryKey val epochDay: Long,
    /** 1 (awful) … 5 (great); 0 = not set. */
    val mood: Int = 0,
    val feelings: String = "",
    val reasons: String = "",
    val text: String = "",
    val gratitude: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val feelingList: List<String> get() = feelings.split(',').filter { it.isNotBlank() }
    val reasonList: List<String> get() = reasons.split(',').filter { it.isNotBlank() }
}

@Entity(tableName = "focus_sessions", indices = [Index("habitId")])
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long? = null,
    val label: String = "",
    val startedAt: Long,
    val minutes: Int,
    val completed: Boolean = true,
)

/** A habit together with its subtasks. */
data class HabitWithSubtasks(val habit: Habit, val subtasks: List<Subtask>)

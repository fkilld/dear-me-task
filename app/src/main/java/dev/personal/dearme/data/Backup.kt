package dev.personal.dearme.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupData(
    val habits: List<Habit>,
    val subtasks: List<Subtask>,
    val logs: List<HabitLog>,
    val journal: List<JournalEntry>,
    val focus: List<FocusSession>,
)

/** Plain JSON backup so data can be moved between phones or kept safe. */
object Backup {
    const val VERSION = 1

    fun toJson(habits: List<Habit>, subtasks: List<Subtask>, logs: List<HabitLog>, journal: List<JournalEntry>, focus: List<FocusSession>): String {
        val root = JSONObject()
        root.put("app", "dearme-personal")
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("habits", JSONArray(habits.map { h ->
            JSONObject()
                .put("id", h.id).put("name", h.name).put("emoji", h.emoji).put("colorIndex", h.colorIndex)
                .put("category", h.category).put("timeOfDay", h.timeOfDay.name).put("repeatType", h.repeatType.name)
                .put("weekdays", h.weekdays).put("timesPerWeek", h.timesPerWeek).put("intervalDays", h.intervalDays)
                .put("monthDays", h.monthDays).put("goalCount", h.goalCount).put("goalUnit", h.goalUnit)
                .put("reminders", h.reminders).put("startDate", h.startDate).put("endDate", h.endDate ?: JSONObject.NULL)
                .put("notes", h.notes).put("archived", h.archived).put("sortOrder", h.sortOrder)
                .put("routineId", h.routineId ?: JSONObject.NULL).put("createdAt", h.createdAt)
        }))
        root.put("subtasks", JSONArray(subtasks.map {
            JSONObject().put("id", it.id).put("habitId", it.habitId).put("title", it.title).put("sortOrder", it.sortOrder)
        }))
        root.put("logs", JSONArray(logs.map {
            JSONObject().put("habitId", it.habitId).put("epochDay", it.epochDay).put("count", it.count)
                .put("skipped", it.skipped).put("doneSubtasks", it.doneSubtasks).put("updatedAt", it.updatedAt)
        }))
        root.put("journal", JSONArray(journal.map {
            JSONObject().put("epochDay", it.epochDay).put("mood", it.mood).put("feelings", it.feelings)
                .put("reasons", it.reasons).put("text", it.text).put("gratitude", it.gratitude).put("updatedAt", it.updatedAt)
        }))
        root.put("focus", JSONArray(focus.map {
            JSONObject().put("id", it.id).put("habitId", it.habitId ?: JSONObject.NULL).put("label", it.label)
                .put("startedAt", it.startedAt).put("minutes", it.minutes).put("completed", it.completed)
        }))
        return root.toString(2)
    }

    private inline fun <T> JSONArray?.mapObjects(f: (JSONObject) -> T): List<T> =
        if (this == null) emptyList() else (0 until length()).map { f(getJSONObject(it)) }

    private fun JSONObject.optLongOrNull(key: String): Long? = if (isNull(key) || !has(key)) null else getLong(key)
    private fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key) || !has(key)) null else getString(key)

    fun fromJson(json: String): BackupData {
        val root = JSONObject(json)
        require(root.optString("app") == "dearme-personal") { "This file is not a Dear Me backup." }
        val habits = root.optJSONArray("habits").mapObjects { o ->
            Habit(
                id = o.getLong("id"), name = o.getString("name"), emoji = o.optString("emoji", "✨"),
                colorIndex = o.optInt("colorIndex"), category = o.optString("category", "Custom"),
                timeOfDay = runCatching { TimeOfDay.valueOf(o.getString("timeOfDay")) }.getOrDefault(TimeOfDay.ANYTIME),
                repeatType = runCatching { RepeatType.valueOf(o.getString("repeatType")) }.getOrDefault(RepeatType.DAILY),
                weekdays = o.optInt("weekdays", ALL_WEEKDAYS), timesPerWeek = o.optInt("timesPerWeek", 3),
                intervalDays = o.optInt("intervalDays", 2), monthDays = o.optString("monthDays"),
                goalCount = o.optInt("goalCount", 1), goalUnit = o.optString("goalUnit", "times"),
                reminders = o.optString("reminders"), startDate = o.getLong("startDate"), endDate = o.optLongOrNull("endDate"),
                notes = o.optString("notes"), archived = o.optBoolean("archived"), sortOrder = o.optInt("sortOrder"),
                routineId = o.optStringOrNull("routineId"), createdAt = o.optLong("createdAt"),
            )
        }
        val subtasks = root.optJSONArray("subtasks").mapObjects { o ->
            Subtask(o.getLong("id"), o.getLong("habitId"), o.getString("title"), o.optInt("sortOrder"))
        }
        val logs = root.optJSONArray("logs").mapObjects { o ->
            HabitLog(o.getLong("habitId"), o.getLong("epochDay"), o.optInt("count"), o.optBoolean("skipped"), o.optString("doneSubtasks"), o.optLong("updatedAt"))
        }
        val journal = root.optJSONArray("journal").mapObjects { o ->
            JournalEntry(o.getLong("epochDay"), o.optInt("mood"), o.optString("feelings"), o.optString("reasons"), o.optString("text"), o.optString("gratitude"), o.optLong("updatedAt"))
        }
        val focus = root.optJSONArray("focus").mapObjects { o ->
            FocusSession(o.getLong("id"), o.optLongOrNull("habitId"), o.optString("label"), o.getLong("startedAt"), o.getInt("minutes"), o.optBoolean("completed", true))
        }
        return BackupData(habits, subtasks, logs, journal, focus)
    }
}

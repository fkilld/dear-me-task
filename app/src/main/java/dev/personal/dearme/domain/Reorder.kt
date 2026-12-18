package dev.personal.dearme.domain

import dev.personal.dearme.data.TimeOfDay

/** A row of the Today list while reordering: a time-of-day section header or a habit. */
sealed interface TodayRow {
    val key: Any

    data class Header(val timeOfDay: TimeOfDay) : TodayRow {
        override val key: Any get() = "h_${timeOfDay.name}"
    }

    data class Item(val habitId: Long) : TodayRow {
        override val key: Any get() = habitId
    }
}

/** Pure logic behind drag and drop on the Today screen. */
object Reorder {
    /** One header per time of day (even empty ones, so they can be dropped into), each followed by its habits in order. */
    fun rowsFor(habits: List<Pair<Long, TimeOfDay>>): List<TodayRow> = TimeOfDay.entries.flatMap { tod ->
        listOf(TodayRow.Header(tod)) + habits.filter { it.second == tod }.map { TodayRow.Item(it.first) }
    }

    /**
     * Move the row at [from] to [to]. Only habits move, and never above the first header, so every habit
     * stays inside a section. Returns the rows unchanged when the move isn't allowed.
     */
    fun move(rows: List<TodayRow>, from: Int, to: Int): List<TodayRow> {
        if (from !in rows.indices || to !in rows.indices || from == to) return rows
        if (rows[from] !is TodayRow.Item || to == 0) return rows
        return rows.toMutableList().apply { add(to, removeAt(from)) }
    }

    /** The habits in display order and the time of day each one now sits under. */
    fun result(rows: List<TodayRow>): Pair<List<Long>, Map<Long, TimeOfDay>> {
        val ids = mutableListOf<Long>()
        val sections = mutableMapOf<Long, TimeOfDay>()
        var current: TimeOfDay? = null
        rows.forEach { row ->
            when (row) {
                is TodayRow.Header -> current = row.timeOfDay
                is TodayRow.Item -> {
                    ids += row.habitId
                    current?.let { sections[row.habitId] = it }
                }
            }
        }
        return ids to sections
    }

    /**
     * Fit the new order of the habits shown today into the order of all habits: the slots the shown habits
     * occupy are refilled in their new order, and habits not shown today keep their places.
     */
    fun merge(all: List<Long>, shownInNewOrder: List<Long>): List<Long> {
        val allSet = all.toSet()
        val shown = shownInNewOrder.filter { it in allSet }.distinct()
        val shownSet = shown.toSet()
        val next = shown.iterator()
        return all.map { id -> if (id in shownSet) next.next() else id }
    }
}

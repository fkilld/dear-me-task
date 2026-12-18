package dev.personal.dearme

import dev.personal.dearme.data.TimeOfDay
import dev.personal.dearme.domain.Reorder
import dev.personal.dearme.domain.TodayRow
import dev.personal.dearme.domain.TodayRow.Header
import dev.personal.dearme.domain.TodayRow.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ReorderTest {
    private val m = TimeOfDay.MORNING
    private val a = TimeOfDay.AFTERNOON
    private val e = TimeOfDay.EVENING
    private val any = TimeOfDay.ANYTIME

    private val rows = Reorder.rowsFor(listOf(1L to m, 2L to m, 3L to e))

    @Test fun rowsFor_everySectionHasAHeader() {
        assertEquals(
            listOf<TodayRow>(Header(m), Item(1), Item(2), Header(a), Header(e), Item(3), Header(any)),
            rows,
        )
    }

    @Test fun move_withinSection() {
        val moved = Reorder.move(rows, 2, 1)
        assertEquals(listOf(2L, 1L, 3L), Reorder.result(moved).first)
    }

    @Test fun move_intoEmptySectionChangesTimeOfDay() {
        // Drag habit 2 down past the Afternoon header.
        val moved = Reorder.move(rows, 2, 3)
        val (ids, sections) = Reorder.result(moved)
        assertEquals(listOf(1L, 2L, 3L), ids)
        assertEquals(a, sections[2L])
        assertEquals(m, sections[1L])
        assertEquals(e, sections[3L])
    }

    @Test fun move_upIntoEarlierSection() {
        // Habit 3 (Evening) dragged up above the Evening header lands at the end of Afternoon.
        val moved = Reorder.move(rows, 5, 4)
        assertEquals(a, Reorder.result(moved).second[3L])
    }

    @Test fun move_refusesHeadersAndTheTopSlot() {
        assertSame(rows, Reorder.move(rows, 0, 2))   // headers don't move
        assertSame(rows, Reorder.move(rows, 1, 0))   // nothing goes above the first header
        assertSame(rows, Reorder.move(rows, 1, 99))  // out of range
    }

    @Test fun merge_keepsHabitsNotShownInPlace() {
        // Habits 10 and 20 aren't due today; 1, 2 and 3 are, and were reordered to 3, 1, 2.
        val all = listOf(1L, 10L, 2L, 20L, 3L)
        assertEquals(listOf(3L, 10L, 1L, 20L, 2L), Reorder.merge(all, listOf(3L, 1L, 2L)))
    }

    @Test fun merge_ignoresUnknownAndDuplicateIds() {
        assertEquals(listOf(2L, 1L), Reorder.merge(listOf(1L, 2L), listOf(2L, 99L, 2L, 1L)))
    }
}

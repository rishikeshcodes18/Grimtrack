package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReorderTest {

    private val abcd = listOf("a", "b", "c", "d")

    @Test fun moved_down_shiftsOthersUp() = assertEquals(listOf("b", "c", "a", "d"), abcd.moved(0, 2))

    @Test fun moved_up_shiftsOthersDown() = assertEquals(listOf("a", "d", "b", "c"), abcd.moved(3, 1))

    @Test fun moved_sameIndex_unchanged() = assertEquals(abcd, abcd.moved(2, 2))

    @Test fun moved_toEnds() {
        assertEquals(listOf("b", "c", "d", "a"), abcd.moved(0, 3))
        assertEquals(listOf("d", "a", "b", "c"), abcd.moved(3, 0))
    }

    @Test fun moved_outOfRange_throws() {
        assertThrows(IllegalArgumentException::class.java) { abcd.moved(0, 4) }
        assertThrows(IllegalArgumentException::class.java) { abcd.moved(-1, 2) }
    }

    @Test fun mergeOrder_allVisible_isNewOrder() =
        assertEquals(listOf(3L, 1L, 2L), mergeOrder(listOf(1, 2, 3), listOf(3, 1, 2)))

    @Test fun mergeOrder_hiddenKeepTheirSlots() =
        assertEquals(listOf(5L, 2L, 1L, 4L, 3L), mergeOrder(listOf(1, 2, 3, 4, 5), listOf(5, 1, 3)))

    @Test fun mergeOrder_archivedNeverMoves() {
        val all = listOf(1L, 9L, 2L, 3L)
        val merged = mergeOrder(all, listOf(3, 2, 1))
        assertEquals(1, merged.indexOf(9L))
        assertEquals(listOf(3L, 9L, 2L, 1L), merged)
    }

    @Test fun mergeOrder_unknownVisibleIdDropped() =
        assertEquals(listOf(2L, 1L), mergeOrder(listOf(1, 2), listOf(2, 99, 1)))

    @Test fun renumber_returnsOnlyChanged() =
        assertEquals(mapOf(3L to 1, 2L to 2), renumber(mapOf(1L to 0, 2L to 1, 3L to 2), listOf(1, 3, 2)))

    @Test fun renumber_closesGapsAndTies() =
        assertEquals(mapOf(4L to 1, 7L to 2), renumber(mapOf(1L to 0, 4L to 5, 7L to 5), listOf(1, 4, 7)))

    @Test fun renumber_sameOrder_empty() =
        assertEquals(emptyMap<Long, Int>(), renumber(mapOf(1L to 0, 2L to 1), listOf(1, 2)))
}

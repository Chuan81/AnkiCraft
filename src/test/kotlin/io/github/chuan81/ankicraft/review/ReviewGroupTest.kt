package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReviewGroupTest {
    private val first = Card("1", "front", "back")
    private val second = first.copy(id = "2")

    @Test
    fun rejectsSizesOutsideRange() {
        for (size in listOf(-1, 0, 21)) {
            assertThrows(IllegalArgumentException::class.java) { ReviewGroup(size) }
        }
    }

    @Test
    fun countsByIdEvenWhenCardTextChangesOrMatches() {
        val group = ReviewGroup(2)
        assertEquals(0, group.completed)
        assertFalse(group.seen(first))
        assertFalse(group.record(first))

        val edited = first.copy(front = "edited")
        assertTrue(group.seen(edited))
        assertFalse(group.record(edited))
        assertEquals(1, group.completed)
        assertFalse(group.seen(second))
        assertTrue(group.record(second))
        assertEquals(2, group.completed)
        assertFalse(group.record(second))
    }

    @Test
    fun singleCardGroupCompletesOnceAndIgnoresFurtherCards() {
        val group = ReviewGroup(1)
        assertTrue(group.record(first))
        assertFalse(group.record(first))
        assertFalse(group.record(second))
        assertEquals(1, group.completed)
        assertTrue(group.seen(first))
        assertFalse(group.seen(second))
    }

    @Test
    fun largestGroupSignalsCompletionOnlyOnTwentiethDistinctCard() {
        val group = ReviewGroup(20)
        for (index in 1..20) {
            val card = first.copy(id = index.toString())
            assertEquals(index == 20, group.record(card))
            assertFalse(group.record(card))
            assertEquals(index, group.completed)
        }
    }
}

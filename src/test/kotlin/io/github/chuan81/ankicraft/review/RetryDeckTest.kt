package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class RetryDeckTest {
    private val deck = RetryDeck()
    private fun card(id: Int) = Card(id.toString(), "front", "back")

    @Test
    fun latestGradeAndTextWinWithoutDuplicates() {
        deck.record(card(1), Rating.AGAIN)
        deck.record(card(2), Rating.HARD)
        val updated = card(1).copy(back = "updated")
        deck.record(updated, Rating.HARD)
        assertEquals(listOf(updated, card(2)), deck.snapshot())
        deck.record(updated, Rating.GOOD)
        deck.record(card(2), Rating.EASY)
        assertTrue(deck.snapshot().isEmpty())
    }

    @Test
    fun evictsLeastRecentlyGradedAndClearsSession() {
        for (id in 1..32) deck.record(card(id), Rating.AGAIN)
        deck.record(card(1), Rating.HARD)
        deck.record(card(33), Rating.AGAIN)
        val practice = deck.snapshot()
        assertEquals(32, practice.size)
        assertEquals(listOf(card(33), card(1)), practice.take(2))
        assertFalse(card(2) in practice)
        assertEquals(practice, deck.snapshot())
        deck.clear()
        assertTrue(deck.snapshot().isEmpty())
        assertEquals(32, practice.size)
    }
}

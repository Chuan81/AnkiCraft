package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ReviewGateTest {
    private val gate = ReviewGate()

    @Test
    fun quietRoundsUpAndExpiresExactlyAfterTenMinutes() {
        assertEquals(0, gate.remainingSeconds(10))
        assertTrue(gate.toggleQuiet(10))
        assertEquals(600, gate.remainingSeconds(10))
        assertEquals(1, gate.remainingSeconds(600009))
        assertNull(gate.begin(600009, 0, 100, 0, false))
        assertEquals(0, gate.remainingSeconds(600010))
        assertNotNull(gate.begin(600010, 0, 100, 0, false))
    }

    @Test
    fun lateAutomaticReadCannotInterruptManualReviewEvenAfterResume() {
        val old = gate.begin(0, 60, 100, 0, false)!!
        assertTrue(gate.toggleQuiet(1))
        val manual = gate.begin(2, 60, 0, 99, true)!!
        assertFalse(gate.toggleQuiet(3))
        assertFalse(gate.finish(old))
        assertTrue(gate.finish(manual))
        assertNull(gate.begin(4, 60, 100, 0, false))
        assertNotNull(gate.begin(4, 0, 100, 0, false))
    }

    @Test
    fun quietPreservesManualReadAndLogoutClearsQuietState() {
        val manual = gate.begin(0, 0, 0, 99, true)!!
        gate.toggleQuiet(1)
        assertTrue(gate.finish(manual))
        val next = gate.begin(2, 0, 0, 99, true)!!
        gate.reset()
        assertEquals(0, gate.remainingSeconds(3))
        assertFalse(gate.finish(next))
        assertNotNull(gate.begin(3, 60, 100, 0, false))
    }

    @Test
    fun probabilityAndCooldownBoundaries() {
        assertNull(gate.begin(0, 60, 0, 0, false))
        assertNull(gate.begin(0, 60, 20, 20, false))
        val token = gate.begin(0, 60, 20, 19, false)!!
        assertTrue(gate.finish(token))
        assertNull(gate.begin(59999, 60, 100, 99, false))
        assertNotNull(gate.begin(60000, 60, 100, 99, false))
    }

    @Test
    fun manualBypassesCooldownButNotPendingAndLogoutInvalidatesOldRead() {
        val token = gate.begin(0, 20, 100, 0, false)!!
        assertNull(gate.begin(1, 20, 0, 99, true))
        assertTrue(gate.finish(token))
        val old = gate.begin(2, 20, 0, 99, true)!!
        gate.reset()
        val current = gate.begin(3, 20, 100, 0, false)!!
        assertFalse(gate.finish(old))
        assertTrue(gate.finish(current))
        assertFalse(gate.finish(current))
    }
}

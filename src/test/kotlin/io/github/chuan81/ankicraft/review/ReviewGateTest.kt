package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ReviewGateTest {
    private val gate = ReviewGate()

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

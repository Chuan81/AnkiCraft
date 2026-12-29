package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ReviewGateTest {
    private val gate = ReviewGate()

    @Test
    fun acceptingUsesOriginalCooldownAndOnlyStartsOneRead() {
        gate.invite(100, 10, 100, 99)
        assertEquals(6L, gate.secondsLeft(100))
        val token = gate.begin(5100, 10, 0, 99, true)!!
        assertEquals(0L, gate.secondsLeft(5100))
        assertNull(gate.begin(5200, 10, 100, 0, true))
        gate.invite(5300, 0, 100, 0)
        assertEquals(0L, gate.secondsLeft(5300))
        assertTrue(gate.finish(token))
        assertNull(gate.begin(10099, 10, 100, 0, false))
        assertNotNull(gate.begin(10100, 10, 100, 0, false))
    }

    @Test
    fun ignoredInviteExpiresWithoutExtendingOrBlockingFutureRequests() {
        gate.invite(0, 0, 30, 30)
        assertEquals(0L, gate.secondsLeft(0))
        gate.invite(0, 0, 30, 29)
        gate.invite(5999, 0, 100, 0)
        assertEquals(1L, gate.secondsLeft(5999))
        assertEquals(0L, gate.secondsLeft(6000))
        gate.invite(6000, 0, 100, 0)
        assertEquals(6L, gate.secondsLeft(6000))
        gate.reset()
        assertEquals(0L, gate.secondsLeft(6001))
        assertNotNull(gate.begin(6001, 60, 100, 0, false))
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

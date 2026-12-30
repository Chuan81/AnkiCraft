package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ThreatCheckTest {
    private val check = ThreatCheck()

    @Test
    fun onlyDangerIsCachedAndRadiusChangesTakeEffectImmediately() {
        assertTrue(check.safe(0, 0) { error("disabled") })
        assertTrue(check.safe(1, 12) { false })
        assertFalse(check.safe(2, 12) { true })
        assertFalse(check.safe(11, 12) { error("too soon") })
        assertTrue(check.safe(12, 12) { false })
        assertFalse(check.safe(13, 12) { true })
        assertTrue(check.safe(14, 4) { it > 6 })
    }

    @Test
    fun waitsForClearanceAndExpiresWithoutPollingWhileIdle() {
        val events = ActivityBuffer()
        val fired = mutableListOf<String>()
        var scans = 0
        fun tick(time: Int) {
            val ready = events.hasPending && check.safe(time, 8) { scans++; time != 10 }
            events.tick(ready) { fired.add(it) }
        }
        events.signal("eat")
        (0..10).forEach(::tick)
        assertEquals(2, scans)
        events.signal("land")
        (11..100).forEach(::tick)
        assertEquals(listOf("eat"), fired)
        assertFalse(events.hasPending)
        assertEquals(11, scans)
    }
}

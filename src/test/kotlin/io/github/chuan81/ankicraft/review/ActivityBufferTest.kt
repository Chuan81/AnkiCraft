package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ActivityBufferTest {
    private val buffer = ActivityBuffer()
    private val fired = mutableListOf<String>()

    private fun tick(ready: Boolean = true) = buffer.tick(ready) { fired.add(it) }

    @Test
    fun quietDropsWaitingAndNewSignalsEvenWhileUnsafe() {
        buffer.signal("eat")
        tick(false)
        buffer.signal("land")
        buffer.tick(ready = false, quiet = true) { error("muted") }
        buffer.signal("drink")
        buffer.tick(ready = true, quiet = true) { error("muted") }
        buffer.signal("wake_up")
        tick()
        assertEquals(listOf("wake_up"), fired)
    }

    @Test
    fun miningCountsCompleteSetsOfSixteen() {
        repeat(15) { buffer.mined(); tick() }
        assertEquals(emptyList<String>(), fired)
        buffer.mined()
        tick()
        repeat(100) { tick() }
        repeat(16) { buffer.mined() }
        tick()
        assertEquals(listOf("mine_blocks", "mine_blocks"), fired)
    }

    @Test
    fun burstsCoalescePerEventEvenWithoutGlobalCooldown() {
        repeat(100) {
            buffer.signal("pickup")
            if (it == 1) buffer.signal("level_up")
            tick()
        }
        buffer.signal("pickup")
        tick()
        assertEquals(listOf("pickup", "level_up", "pickup"), fired)
    }

    @Test
    fun waitsBrieflyForSafeGroundButDropsStaleSignals() {
        buffer.signal("land")
        repeat(79) { tick(false) }
        buffer.signal("stop_gliding")
        tick()
        buffer.signal("respawn")
        repeat(80) { tick(false) }
        tick()
        assertEquals(listOf("land", "stop_gliding"), fired)
    }
}

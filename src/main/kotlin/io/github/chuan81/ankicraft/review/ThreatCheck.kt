package io.github.chuan81.ankicraft.review

/** Only cache danger. Never authorize a new prompt from an old all-clear. */
internal class ThreatCheck {
    private var blockedAt: Int? = null
    private var lastRadius = 0

    fun safe(tick: Int, radius: Int, scan: (Int) -> Boolean): Boolean {
        if (radius == 0) return true
        if (radius == lastRadius && blockedAt?.let { tick - it in 0 until 10 } == true) return false
        lastRadius = radius
        blockedAt = if (scan(radius)) tick else null
        return blockedAt == null
    }
}

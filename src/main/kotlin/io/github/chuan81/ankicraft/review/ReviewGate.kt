package io.github.chuan81.ankicraft.review

/** Client thread only. Invalidate any outstanding read when the player disconnects. */
internal class ReviewGate {
    private var session = 0L
    var pending = false
        private set
    private var lastPrompt: Long? = null

    fun begin(now: Long, cooldownSeconds: Int, chance: Int, roll: Int, manual: Boolean): Long? {
        if (pending) return null
        if (!manual && (roll >= chance || lastPrompt?.let { now - it < cooldownSeconds * 1000L } == true)) {
            return null
        }
        pending = true
        lastPrompt = now
        return session
    }

    fun finish(token: Long): Boolean {
        if (session != token || !pending) return false
        pending = false
        return true
    }

    fun reset() {
        session++
        pending = false
        lastPrompt = null
    }
}

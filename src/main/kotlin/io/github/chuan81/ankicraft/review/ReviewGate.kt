package io.github.chuan81.ankicraft.review

/** Client thread only. Invalidate any outstanding read when the player disconnects. */
internal class ReviewGate {
    private var session = 0L
    private var pending = false
    private var lastPrompt: Long? = null
    private var inviteUntil: Long? = null

    private fun invited(now: Long) = inviteUntil?.let { now < it } == true

    private fun eligible(now: Long, cooldownSeconds: Int, chance: Int, roll: Int) =
        !pending && !invited(now) && roll < chance &&
            lastPrompt?.let { now - it < cooldownSeconds * 1000L } != true

    fun invite(now: Long, cooldownSeconds: Int, chance: Int, roll: Int) {
        if (!eligible(now, cooldownSeconds, chance, roll)) return
        lastPrompt = now
        inviteUntil = now + 6000L
    }

    fun secondsLeft(now: Long) = inviteUntil?.let { ((it - now).coerceAtLeast(0L) + 999L) / 1000L } ?: 0L

    fun begin(now: Long, cooldownSeconds: Int, chance: Int, roll: Int, manual: Boolean): Long? {
        if (pending) return null
        if (!manual && !eligible(now, cooldownSeconds, chance, roll)) return null
        // Accepting an invitation consumes the original prompt's cooldown just once.
        if (!invited(now)) lastPrompt = now
        inviteUntil = null
        pending = true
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
        inviteUntil = null
    }
}

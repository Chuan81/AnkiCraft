package io.github.chuan81.ankicraft.review

/** Client thread only. Invalidate any outstanding read when the player disconnects. */
internal class ReviewGate {
    private var session = 0L
    private enum class Read { AUTO, MANUAL }
    private var pending: Read? = null
    val busy get() = pending != null
    private var lastPrompt: Long? = null
    private var inviteUntil: Long? = null
    private var quietUntil: Long? = null

    fun remainingSeconds(now: Long): Int {
        val end = quietUntil ?: return 0
        return (((end - now).coerceAtLeast(0) + 999) / 1000).toInt()
    }

    fun toggleQuiet(now: Long, minutes: Int = 10): Boolean {
        if (remainingSeconds(now) > 0) {
            quietUntil = null
            return false
        }
        inviteUntil = null
        quietUntil = now + minutes * 60_000L
        // An old result must stay invalid even after early resume or a new manual read.
        if (pending == Read.AUTO) {
            session++
            pending = null
        }
        return true
    }

    private fun invited(now: Long) = inviteUntil?.let { now < it } == true

    private fun eligible(now: Long, cooldownSeconds: Int, chance: Int, roll: Int) =
        pending == null && remainingSeconds(now) == 0 && !invited(now) && roll < chance &&
            lastPrompt?.let { now - it < cooldownSeconds * 1000L } != true

    fun invite(now: Long, cooldownSeconds: Int, chance: Int, roll: Int) {
        if (!eligible(now, cooldownSeconds, chance, roll)) return
        lastPrompt = now
        inviteUntil = now + 6000L
    }

    fun secondsLeft(now: Long) = inviteUntil?.let { ((it - now).coerceAtLeast(0L) + 999L) / 1000L } ?: 0L

    fun begin(now: Long, cooldownSeconds: Int, chance: Int, roll: Int, manual: Boolean): Long? {
        if (pending != null) return null
        if (!manual && !eligible(now, cooldownSeconds, chance, roll)) return null
        // Accepting an invitation consumes the original prompt's cooldown just once.
        if (!invited(now)) lastPrompt = now
        inviteUntil = null
        pending = if (manual) Read.MANUAL else Read.AUTO
        return session
    }

    fun finish(token: Long): Boolean {
        if (session != token || pending == null) return false
        pending = null
        return true
    }

    fun reset() {
        session++
        pending = null
        quietUntil = null
        lastPrompt = null
        inviteUntil = null
    }
}

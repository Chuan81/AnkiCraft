package io.github.chuan81.ankicraft.review

/** Client thread only. Invalidate any outstanding read when the player disconnects. */
internal class ReviewGate {
    private var session = 0L
    private enum class Read { AUTO, MANUAL }
    private var pending: Read? = null
    private var lastPrompt: Long? = null
    private var quietUntil: Long? = null

    fun remainingSeconds(now: Long): Int {
        val end = quietUntil ?: return 0
        return (((end - now).coerceAtLeast(0) + 999) / 1000).toInt()
    }

    fun toggleQuiet(now: Long): Boolean {
        if (remainingSeconds(now) > 0) {
            quietUntil = null
            return false
        }
        quietUntil = now + 10 * 60_000L
        // An old result must stay invalid even after early resume or a new manual read.
        if (pending == Read.AUTO) {
            session++
            pending = null
        }
        return true
    }

    fun begin(now: Long, cooldownSeconds: Int, chance: Int, roll: Int, manual: Boolean): Long? {
        if (pending != null || (!manual && remainingSeconds(now) > 0)) return null
        if (!manual && (roll >= chance || lastPrompt?.let { now - it < cooldownSeconds * 1000L } == true)) {
            return null
        }
        pending = if (manual) Read.MANUAL else Read.AUTO
        lastPrompt = now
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
    }
}

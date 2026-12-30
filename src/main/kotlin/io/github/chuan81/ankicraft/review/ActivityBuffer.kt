package io.github.chuan81.ankicraft.review

/** Short-lived client signals only. Coalesce bursts even if global cooldown is zero. */
internal class ActivityBuffer {
    private var blocks = 0
    private var time = 0L
    private val last = mutableMapOf<String, Long>()
    private val pending = linkedSetOf<String>()
    val hasPending get() = pending.isNotEmpty()

    fun mined() {
        if (++blocks == 16) {
            blocks = 0
            signal("mine_blocks")
        }
    }

    fun signal(event: String) {
        val previous = last[event]
        if (previous != null && time - previous < 100) return
        last[event] = time
        pending.add(event)
    }

    fun tick(ready: Boolean, quiet: Boolean = false, trigger: (String) -> Unit) {
        time++
        if (quiet) {
            pending.clear()
            return
        }
        if (pending.isEmpty()) return
        val it = pending.iterator()
        while (it.hasNext()) {
            val id = it.next()
            // Briefly wait for landing or for the damage animation to end.
            if (time - last.getValue(id) > 80) it.remove()
            else if (ready) {
                it.remove()
                trigger(id)
            }
        }
    }
}

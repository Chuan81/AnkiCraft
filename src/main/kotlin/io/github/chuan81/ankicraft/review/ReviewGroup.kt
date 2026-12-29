package io.github.chuan81.ankicraft.review

/** Tracks distinct successfully graded cards from one review source. */
internal class ReviewGroup(val size: Int) {
    init {
        require(size in 1..20) { "Review group size must be in 1..20" }
    }

    private val gradedIds = mutableSetOf<String>()

    val completed: Int get() = gradedIds.size

    /** Call after grade succeeds. Returns true only on the transition to a full group. */
    fun record(card: Card): Boolean {
        if (completed == size || !gradedIds.add(card.id)) return false
        return completed == size
    }

    fun seen(card: Card): Boolean = card.id in gradedIds
}

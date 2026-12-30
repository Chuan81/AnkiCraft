package io.github.chuan81.ankicraft.review

/** Plain text only. IDs are opaque and unique within the current source. */
data class Card(
    val id: String,
    val front: String,
    val back: String,
    val isCloze: Boolean = false,
    val recallAnswer: String = back
)

enum class Rating(val ease: Int) { AGAIN(1), HARD(2), GOOD(3), EASY(4) }

/** Called serially on the review worker. Implementations may perform blocking I/O. */
interface ReviewSource {
    /** Null means the current deck has no eligible cards. */
    fun next(): Card?
    /** Return only after the grade has been persisted, or throw on failure. */
    fun grade(card: Card, rating: Rating)
}

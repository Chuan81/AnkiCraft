package io.github.chuan81.ankicraft.review

/** Client-thread aggregates for one connection. No card data or individual timings. */
internal class SessionStats {
    private val counts = IntArray(Rating.entries.size)
    val total get() = counts.sum()
    var elapsedMillis = 0L
        private set
    val averageMillis get() = if (total == 0) 0L else elapsedMillis / total

    fun count(rating: Rating) = counts[rating.ordinal]

    fun record(rating: Rating, elapsed: Long) {
        counts[rating.ordinal]++
        elapsedMillis += elapsed.coerceAtLeast(0L)
    }
}

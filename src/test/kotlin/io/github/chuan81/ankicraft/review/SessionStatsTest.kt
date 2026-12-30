package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SessionStatsTest {
    @Test
    fun countsEverySubmissionAndWeightsAverageByGrades() {
        val stats = SessionStats()
        Rating.entries.forEach { stats.record(it, 1_000L) }
        stats.record(Rating.AGAIN, 6_000L)
        assertEquals(5, stats.total)
        assertEquals(listOf(2, 1, 1, 1), Rating.entries.map(stats::count))
        assertEquals(10_000L, stats.elapsedMillis)
        assertEquals(2_000L, stats.averageMillis)
    }

    @Test
    fun newSessionIsEmptyAndIndependentOfLateGrades() {
        val previous = SessionStats()
        val next = SessionStats()
        previous.record(Rating.GOOD, 1_000L)
        assertEquals(0, next.total)
        assertEquals(0L, next.averageMillis)
        next.record(Rating.HARD, -1L)
        assertEquals(0L, next.elapsedMillis)
        assertEquals(0, next.count(Rating.GOOD))
    }
}

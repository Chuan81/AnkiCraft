package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class OfflineSourceTest {
    @TempDir
    lateinit var directory: Path

    private val deck get() = directory.resolve("cards.tsv")

    private fun open(at: Instant = Instant.EPOCH) =
        OfflineSource(directory, Clock.fixed(at, ZoneOffset.UTC))

    @Test
    fun createsSamplesOnlyWhenMissing() {
        val sample = checkNotNull(open().next())
        assertEquals(sample, open().next())
        Files.writeString(deck, "")
        assertNull(open().next())
    }

    @Test
    fun importsAnkiTextAndDistinguishesDuplicates() {
        Files.writeString(deck,
            "\uFEFF#separator:tab\r\n#html:false\r\n\nincomplete\n\tmissing\n" +
                "\"你\t好\"\t\"a \"\"quote\"\"\r\n#continued\"\ttag\r\n" +
                "a\\tb\tc\\nd\\\\e\\q\n".repeat(2))
        val source = open()
        val first = checkNotNull(source.next())
        assertEquals("你\t好", first.front)
        assertEquals("a \"quote\"\n#continued", first.back)
        source.grade(first, Rating.GOOD)
        val second = checkNotNull(source.next())
        assertEquals("a\tb", second.front)
        assertEquals("c\nd\\e\\q", second.back)
        source.grade(second, Rating.EASY)
        val third = checkNotNull(open().next())
        assertNotEquals(second.id, third.id)
        assertEquals(second.copy(id = third.id), third)
    }

    @Test
    fun respectsAllDueBoundariesAfterRestartAndReordering() {
        val intervals = mapOf(
            Rating.AGAIN to Duration.ofMinutes(1),
            Rating.HARD to Duration.ofDays(1),
            Rating.GOOD to Duration.ofDays(3),
            Rating.EASY to Duration.ofDays(7)
        )
        for ((rating, delay) in intervals) {
            Files.writeString(deck, "$rating\tanswer\n")
            val source = open()
            val card = checkNotNull(source.next())
            source.grade(card, rating)
            assertNull(source.next())
            val due = Instant.EPOCH.plus(delay)
            assertNull(open(due.minusMillis(1)).next())
            Files.writeString(deck, "new\tcard\n$rating\tanswer\n")
            assertEquals("new", open().next()?.front)
            assertEquals(card, open(due).next())
        }
    }

    @Test
    fun growsPersistedIntervalAndResetsOnAgain() {
        Files.writeString(deck, "front\tback\n")
        val card = checkNotNull(open().next())
        var now = Instant.EPOCH
        fun review(rating: Rating, delay: Duration) {
            open(now).grade(card, rating)
            now = now.plus(delay)
            assertNull(open(now.minusMillis(1)).next())
            assertEquals(card, open(now).next())
        }
        review(Rating.GOOD, Duration.ofDays(3))
        review(Rating.HARD, Duration.ofDays(4))
        review(Rating.GOOD, Duration.ofDays(8))
        review(Rating.EASY, Duration.ofDays(24))
        review(Rating.AGAIN, Duration.ofMinutes(1))
        review(Rating.HARD, Duration.ofDays(1))
    }

    private fun twoWay(at: Instant = Instant.EPOCH) =
        OfflineSource(directory, Clock.fixed(at, ZoneOffset.UTC), reverseCards = true)

    @Test
    fun reverseKeepsLegacyProgressAndSurvivesBeingSwitchedOff() {
        Files.writeString(deck, "Hello\t你好\n")
        val forward = checkNotNull(open().next())
        assertEquals("dbe69887167fc2fbc17602e0ccf757343fbc5bb0ba62b174e0f32dde99353467-1", forward.id)
        open().grade(forward, Rating.GOOD)
        assertNull(open().next())

        val reverse = checkNotNull(twoWay().next())
        assertEquals("你好", reverse.front)
        assertEquals("Hello", reverse.back)
        assertNotEquals(forward.id, reverse.id)
        twoWay().grade(reverse, Rating.AGAIN)
        assertNull(twoWay().next())
        val minute = Instant.EPOCH.plusSeconds(60)
        assertNull(open(minute).next())
        assertEquals(reverse, twoWay(minute).next())

        Files.writeString(deck, "new\tcard\nHello\t你好\n")
        open().grade(checkNotNull(open().next()), Rating.HARD)
        assertEquals(reverse, twoWay(minute).next())
        Files.writeString(deck, "Hello\t你好\n")
        assertEquals(forward, open(Instant.EPOCH.plus(Duration.ofDays(3))).next())
    }

    @Test
    fun alternatesAcrossReopensEvenWhenTheOtherDirectionIsAlreadyDue() {
        Files.writeString(deck, "one\t一\ntwo\t二\n")
        val first = checkNotNull(twoWay().next())
        assertEquals("one", first.front)
        twoWay().grade(first, Rating.AGAIN)
        val minute = Instant.EPOCH.plusSeconds(60)
        val second = checkNotNull(twoWay(minute).next())
        assertEquals("二", second.front)
        twoWay(minute).grade(second, Rating.AGAIN)
        assertEquals(first, twoWay(minute).next())
        twoWay(minute).grade(first, Rating.GOOD)
        assertEquals("一", twoWay(minute).next()?.front)
    }

    @Test
    fun duplicatePairsRemainDistinctAndIdenticalSidesAreNotDoubled() {
        Files.writeString(deck, "A\tB\nA\tB\nsame\tsame\n")
        val source = twoWay()
        val cards = generateSequence { source.next()?.also { source.grade(it, Rating.GOOD) } }
            .take(6).toList()
        assertEquals(5, cards.size)
        assertEquals(5, cards.map { it.id }.toSet().size)
        assertEquals(2, cards.count { it.front == "B" })
        assertNull(twoWay().next())
    }

    @Test
    fun failedReplacementKeepsCardEligible() {
        val source = open()
        val first = checkNotNull(source.next())
        Files.createDirectory(directory.resolve("progress.json"))
        assertThrows(IOException::class.java) { source.grade(first, Rating.GOOD) }
        assertEquals(first, source.next())
    }
}

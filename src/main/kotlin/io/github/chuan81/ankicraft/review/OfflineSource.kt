package io.github.chuan81.ankicraft.review

import com.google.gson.Gson
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.CREATE_NEW
import java.time.Clock
import java.time.Duration
import kotlin.math.ceil

private const val REVERSE_SUFFIX = "-reverse"

/**
 * Use one serial worker per directory. First open creates a sample UTF-8 cards.tsv.
 * Replace it with an Anki plain-text export (tab separator, HTML disabled, front and
 * back first). Reopen to reload edits. Reordering preserves progress. Changing either
 * side creates a new identity. Identical pairs are numbered in file order.
 *
 * progress.json maps IDs to UTC epoch milliseconds and interval days. Within each direction, overdue reviews
 * precede unseen cards. Again resets to one minute. Hard/Good/Easy start at 1/3/7 days
 * and grow by 1.2/2/3 times, rounded up, capped at 3650 days.
 */
class OfflineSource internal constructor(
    directory: Path,
    private val clock: Clock,
    private val reverseCards: Boolean = false
) : ReviewSource {
    constructor(directory: Path) : this(directory, Clock.systemUTC())
    constructor(directory: Path, reverseCards: Boolean) : this(directory, Clock.systemUTC(), reverseCards)

    // Each request reopens the file. A sequence survives restarts and equal timestamps.
    private data class Schedule(val dueMillis: Long, val intervalDays: Int, val reviewOrder: Long?)

    private val progress = directory.resolve("progress.json")
    private val cards: Map<String, Card>
    private var schedules: Map<String, Schedule>

    init {
        Files.createDirectories(directory)
        val deck = directory.resolve("cards.tsv")
        if (Files.notExists(deck)) {
            Files.writeString(deck, "# Front\tBack\nHello\t你好\nThank you\t谢谢\nSee you\t再见\n", CREATE_NEW)
        }
        cards = buildMap {
            for (card in readOfflineCards(deck)) {
                put(card.id, card)
                if (reverseCards && card.front != card.back) {
                    val reverse = Card(card.id + REVERSE_SUFFIX, card.back, card.front)
                    put(reverse.id, reverse)
                }
            }
        }
        schedules = if (Files.notExists(progress)) emptyMap() else {
            val json = JsonParser.parseString(Files.readString(progress)).asJsonObject
            json.entrySet().associate { (id, value) ->
                val row = value.asJsonObject
                val days = row.get("intervalDays").asBigDecimal.intValueExact()
                require(days in 0..3650) { "Invalid interval in $progress for $id" }
                val order = row.get("reviewOrder")?.asBigDecimal?.longValueExact()
                id to Schedule(row.get("dueMillis").asBigDecimal.longValueExact(), days, order)
            }
        }
    }

    override fun next(): Card? {
        val now = clock.millis()
        if (!reverseCards) return nextInDirection(now, false, null)
        val last = schedules.entries.maxByOrNull { it.value.reviewOrder ?: 0L }
            ?.takeIf { it.value.reviewOrder != null }?.key
        val reverseFirst = last != null && !last.endsWith(REVERSE_SUFFIX)
        val previousRow = last?.removeSuffix(REVERSE_SUFFIX)
        return nextInDirection(now, reverseFirst, previousRow)
            ?: nextInDirection(now, !reverseFirst, previousRow)
    }

    private fun nextInDirection(now: Long, reverse: Boolean, previousRow: String?): Card? {
        var unseen: Card? = null
        var overdue: Card? = null
        var earliest = Long.MAX_VALUE
        for (card in cards.values) {
            if (card.id.endsWith(REVERSE_SUFFIX) != reverse) continue
            val schedule = schedules[card.id]
            if (schedule == null) {
                // Prefer a different new word over immediately revealing the same pair in reverse.
                if (unseen == null || (previousRow != null && unseen.id.removeSuffix(REVERSE_SUFFIX) == previousRow)) {
                    unseen = card
                }
            } else if (schedule.dueMillis <= now && schedule.dueMillis < earliest) {
                overdue = card
                earliest = schedule.dueMillis
            }
        }
        return overdue ?: unseen
    }

    override fun grade(card: Card, rating: Rating) {
        require(cards[card.id] == card) { "Unknown offline card" }
        val previous = schedules[card.id]?.intervalDays ?: 0
        val days = when (rating) {
            Rating.AGAIN -> 0
            Rating.HARD -> maxOf(1, ceil(previous * 1.2).toInt())
            Rating.GOOD -> maxOf(3, previous * 2)
            Rating.EASY -> maxOf(7, previous * 3)
        }.coerceAtMost(3650)
        val delay = if (days == 0) Duration.ofMinutes(1) else Duration.ofDays(days.toLong())
        val order = if (reverseCards) {
            (schedules.values.maxOfOrNull { it.reviewOrder ?: 0L } ?: 0L) + 1
        } else {
            schedules[card.id]?.reviewOrder
        }
        val schedule = Schedule(clock.instant().plus(delay).toEpochMilli(), days, order)
        val updated = schedules + (card.id to schedule)
        val temp = Files.createTempFile(progress.parent, "progress-", ".tmp")
        try {
            Files.writeString(temp, Gson().toJson(updated))
            Files.move(temp, progress, ATOMIC_MOVE, REPLACE_EXISTING)
            schedules = updated
        } finally {
            Files.deleteIfExists(temp)
        }
    }
}

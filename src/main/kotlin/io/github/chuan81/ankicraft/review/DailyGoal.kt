package io.github.chuan81.ankicraft.review

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.time.LocalDate

/** Called on the serial review worker for panel reads and confirmed grades. */
internal class DailyGoal(private val directory: Path) {
    data class Progress(val count: Int, val reachedToday: Boolean)

    private val file = directory.resolve("daily-goal.json")

    private data class State(val count: Int = 0, val notified: Boolean = false)

    private fun read(today: LocalDate): State {
        if (Files.notExists(file)) return State()
        val json = JsonParser.parseString(Files.readString(file)).asJsonObject
        if (LocalDate.parse(json.get("date").asString) != today) return State()
        val count = json.get("count").asBigDecimal.intValueExact()
        require(count >= 0)
        return State(count, json.get("notified").asString.toBooleanStrict())
    }

    fun count(today: LocalDate = LocalDate.now()): Int = read(today).count

    fun record(target: Int, today: LocalDate = LocalDate.now()): Progress {
        require(target > 0)
        Files.createDirectories(directory)
        val (previous, notified) = read(today)
        val count = Math.incrementExact(previous)
        val reached = !notified && count >= target
        val updated = JsonObject().apply {
            addProperty("date", today.toString())
            addProperty("count", count)
            addProperty("notified", notified || reached)
        }

        val temp = Files.createTempFile(directory, "daily-goal-", ".tmp")
        try {
            Files.writeString(temp, updated.toString())
            Files.move(temp, file, ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temp)
        }
        return Progress(count, reached)
    }
}

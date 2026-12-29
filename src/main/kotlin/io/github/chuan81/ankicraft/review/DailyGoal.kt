package io.github.chuan81.ankicraft.review

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.time.LocalDate

/** Called on the serial review worker after the card source confirms a grade. */
internal class DailyGoal(private val directory: Path) {
    data class Progress(val count: Int, val reachedToday: Boolean)

    private val file = directory.resolve("daily-goal.json")

    fun record(target: Int, today: LocalDate = LocalDate.now()): Progress {
        require(target > 0)
        Files.createDirectories(directory)
        val previous = if (Files.notExists(file)) null else {
            val json = JsonParser.parseString(Files.readString(file)).asJsonObject
            json.takeIf { LocalDate.parse(it.get("date").asString) == today }
        }
        val count = if (previous == null) 1 else {
            val saved = previous.get("count").asBigDecimal.intValueExact()
            require(saved in 0 until Int.MAX_VALUE)
            saved + 1
        }
        val notified = previous?.let { it.get("notified").asString.toBooleanStrict() } ?: false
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

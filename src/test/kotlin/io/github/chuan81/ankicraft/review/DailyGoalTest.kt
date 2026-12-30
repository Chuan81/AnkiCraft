package io.github.chuan81.ankicraft.review

import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

class DailyGoalTest {
    @TempDir lateinit var directory: Path
    private val today = LocalDate.of(2026, 12, 31)

    @Test
    fun persistsAcrossWorldsAndNotifiesOnceEvenIfTheTargetChanges() {
        fun grade(target: Int) = DailyGoal(directory).record(target, today)
        assertEquals(DailyGoal.Progress(1, false), grade(2))
        assertEquals(DailyGoal.Progress(2, true), grade(2))
        assertEquals(DailyGoal.Progress(3, false), grade(3))
        val json = JsonParser.parseString(Files.readString(directory.resolve("daily-goal.json"))).asJsonObject
        assertEquals(setOf("date", "count", "notified"), json.keySet())
    }

    @Test
    fun resetsCountAndReminderOnTheFirstGradeOfANewLocalDay() {
        val goal = DailyGoal(directory)
        assertEquals(DailyGoal.Progress(1, true), goal.record(1, today))
        val tomorrow = today.plusDays(1)
        assertEquals(DailyGoal.Progress(1, false), goal.record(2, tomorrow))
        assertEquals(DailyGoal.Progress(2, true), goal.record(2, tomorrow))
    }

    @Test
    fun panelReadsNeverCreateProgressOrConsumeTheReminder() {
        val goal = DailyGoal(directory)
        val file = directory.resolve("daily-goal.json")
        assertEquals(0, goal.count(today))
        assertEquals(false, Files.exists(file))
        goal.record(2, today)
        val before = Files.readString(file)
        assertEquals(1, DailyGoal(directory).count(today))
        assertEquals(0, goal.count(today.plusDays(1)))
        assertEquals(before, Files.readString(file))
        assertEquals(DailyGoal.Progress(2, true), goal.record(2, today))
        assertEquals(2, goal.count(today))
    }

    @Test
    fun refusesToOverwriteDamagedProgress() {
        val file = directory.resolve("daily-goal.json")
        val invalid = """{"date":"$today","count":-1,"notified":false}"""
        Files.writeString(file, invalid)
        assertThrows(IllegalArgumentException::class.java) { DailyGoal(directory).record(1, today) }
        assertEquals(invalid, Files.readString(file))
    }
}

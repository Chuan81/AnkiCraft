package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RecallTest {
    @Test
    fun blankSkipsComparison() {
        assertEquals(null, recallMatches(" \t　", "word"))
    }

    @Test
    fun comparesWholeAnswerIgnoringCaseWhitespaceAndCanonicalForm() {
        assertEquals(true, recallMatches(" CAFE\u0301　猫 ", "Café\r\n 猫"))
        assertEquals(false, recallMatches("猫", "猫！"))
        assertEquals(false, recallMatches("cat", "cat\ndog"))
        assertEquals(false, recallMatches("cafe", "café"))
    }
}

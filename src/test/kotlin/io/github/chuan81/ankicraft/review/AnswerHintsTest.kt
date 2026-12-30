package io.github.chuan81.ankicraft.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AnswerHintsTest {
    @Test
    fun skipsSeparatorsAndLimitsDisclosure() {
        assertEquals(listOf("你", "好", "A"), answerHints("「你好」，\nA-12"))
        assertEquals(listOf("c", "a"), answerHints("cat"))
        assertEquals(emptyList<String>(), answerHints("水。"))
    }

    @Test
    fun keepsCombiningMarksFlagsAndJoinedEmojiIntact() {
        assertEquals(listOf("e\u0301", "🇨🇳", "👩🏽‍💻"), answerHints("e\u0301 🇨🇳 👩🏽‍💻!𠮷"))
        assertEquals(listOf("𠮷"), answerHints("𠮷野"))
    }

    @Test
    fun supportsPunctuationOnlyAndEmptyAnswers() {
        assertEquals(listOf("？"), answerHints("？！"))
        assertEquals(emptyList<String>(), answerHints(" \n　"))
    }
}

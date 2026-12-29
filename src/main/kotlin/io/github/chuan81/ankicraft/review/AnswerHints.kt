package io.github.chuan81.ankicraft.review

private val grapheme = Regex("""\X""")
private val content = Regex("""[\p{L}\p{N}\p{S}]""")
private val punctuation = Regex("""\p{P}""")

/** Show at most three clues, leaving a final character hidden on longer answers. */
internal fun answerHints(answer: String): List<String> {
    fun collect(pattern: Regex) = grapheme.findAll(answer)
        .map { it.value }
        .filter { pattern.containsMatchIn(it) }
        .take(4)
        .toList()

    val letters = collect(content).ifEmpty { collect(punctuation) }
    return if (letters.size > 1) letters.dropLast(1) else letters
}

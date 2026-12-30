package io.github.chuan81.ankicraft.review

import java.text.Normalizer

private val whitespace = Regex("""(?U)\s+""")

private fun normalized(text: String) =
    Normalizer.normalize(text, Normalizer.Form.NFC).replace(whitespace, " ").trim()

/** Blank input opts out. The comparison is advisory and never maps to a rating. */
internal fun recallMatches(attempt: String, answer: String): Boolean? {
    val typed = normalized(attempt)
    if (typed.isEmpty()) return null
    return typed.equals(normalized(answer), ignoreCase = true)
}

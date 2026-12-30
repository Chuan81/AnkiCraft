package io.github.chuan81.ankicraft.review

import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat

private val cloze = Regex("""\{\{c([1-9][0-9]*)::([^{}]*)}}""")
private val opening = Regex("""\{\{c[0-9]+::""")

// Reject the whole pattern on malformed or nested markers to avoid partial answers.
private fun clozeGroups(text: String): Set<String> {
    if ("{{c" !in text) return emptySet()
    val groups = linkedSetOf<String>()
    var count = 0
    for (match in cloze.findAll(text)) {
        if (match.groupValues[2].substringBefore("::").isBlank()) return emptySet()
        groups.add(match.groupValues[1])
        count++
    }
    return if (count == opening.findAll(text).count()) groups else emptySet()
}

private fun renderCloze(text: String, hidden: String? = null) = cloze.replace(text) { match ->
    val body = match.groupValues[2]
    if (match.groupValues[1] == hidden) {
        val hint = body.substringAfter("::", "").ifBlank { "..." }
        "[$hint]"
    } else {
        body.substringBefore("::")
    }
}

/** Quoted TSV supports embedded tabs, newlines and doubled quotes. Unquoted
 * fields also accept \n, \t and \\ escapes. Unknown escapes are kept verbatim.
 * Blank rows and # comments are skipped. Only cloze rows allow an empty back. */
internal fun readOfflineCards(path: Path): List<Card> = buildList {
    val digest = MessageDigest.getInstance("SHA-256")
    val counts = mutableMapOf<String, Int>()
    val fields = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var start = 0

    Files.readAllLines(path).forEachIndexed { index, raw ->
        val line = if (index == 0) raw.removePrefix("\uFEFF") else raw
        if (!quoted) {
            if (line.isBlank() || line.trimStart().startsWith('#')) return@forEachIndexed
            start = index + 1
        } else {
            field.append('\n')
        }
        var i = 0
        while (i < line.length) {
            val c = line[i++]
            val next = line.getOrNull(i)
            when {
                quoted && c == '"' && next == '"' -> {
                    field.append('"')
                    i++
                }
                quoted && c == '"' -> quoted = false
                quoted -> field.append(c)
                c == '"' && field.isEmpty() -> quoted = true
                c == '\t' -> {
                    fields.add(field.toString())
                    field.clear()
                }
                c == '\\' && (next == 'n' || next == 't' || next == '\\') -> {
                    field.append(when (next) {
                        'n' -> '\n'
                        't' -> '\t'
                        else -> '\\'
                    })
                    i++
                }
                else -> field.append(c)
            }
        }
        if (quoted) return@forEachIndexed
        fields.add(field.toString())
        field.clear()
        val front = fields.first()
        val back = fields.getOrNull(1).orEmpty()
        val groups = clozeGroups(front)
        if (front.isNotBlank() && (back.isNotBlank() || groups.isNotEmpty())) {
            val key = front.length.toString() + ":" + front + back
            val hash = HexFormat.of().formatHex(digest.digest(key.toByteArray()))
            val occurrence = counts.merge(hash, 1, Int::plus)
            val id = "$hash-$occurrence"
            if (groups.isEmpty()) {
                add(Card(id, front, back))
            } else {
                val answer = renderCloze(front) + if (back.isBlank()) "" else "\n\n$back"
                for (group in groups) {
                    // Keep the prior row's progress on its first deletion.
                    val cardId = if (group == groups.first()) id else "$id-c$group"
                    val target = cloze.findAll(front)
                        .filter { it.groupValues[1] == group }
                        .map { it.groupValues[2].substringBefore("::").trim() }
                        .distinct().joinToString(" ")
                    add(Card(cardId, renderCloze(front, group), answer, isCloze = true, recallAnswer = target))
                }
            }
        }
        fields.clear()
    }
    require(!quoted) { "Unclosed quote in $path at line $start" }
}

package io.github.chuan81.ankicraft.review

import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat

/** Quoted TSV supports embedded tabs, newlines and doubled quotes. Unquoted
 * fields also accept \n, \t and \\ escapes. Unknown escapes are kept verbatim.
 * Blank rows, # comments and rows missing either side are skipped. */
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
        if (fields.size >= 2 && fields[0].isNotBlank() && fields[1].isNotBlank()) {
            val (front, back) = fields
            val key = front.length.toString() + ":" + front + back
            val hash = HexFormat.of().formatHex(digest.digest(key.toByteArray()))
            val occurrence = counts.merge(hash, 1, Int::plus)
            add(Card("$hash-$occurrence", front, back))
        }
        fields.clear()
    }
    require(!quoted) { "Unclosed quote in $path at line $start" }
}

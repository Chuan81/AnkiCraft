package io.github.chuan81.ankicraft.review

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.io.IOException
import java.io.StringReader
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import javax.swing.text.MutableAttributeSet
import javax.swing.text.html.HTML
import javax.swing.text.html.HTMLEditorKit
import javax.swing.text.html.parser.ParserDelegator

class AnkiConnectSource(deck: String, port: Int = 8765, tag: String = "") : ReviewSource {
    init {
        require(port in 1..65535) { "Invalid AnkiConnect port" }
    }

    private val endpoint = URI.create("http://127.0.0.1:$port/")
    private val scope = buildString {
        if (deck.isNotBlank()) {
            append("\"deck:")
            for (c in deck) {
                if (c in "\\\"*_") append('\\')
                append(c)
            }
            append("\" ")
        }
        val name = tag.trim()
        if (name.isNotEmpty()) {
            require(name.none { it.isWhitespace() || it.isISOControl() }) { "Expected one Anki tag" }
            // Anki's plain tag search includes descendants and reserves "none".
            // Encode punctuation as Rust regex literals, including quotes and backslashes.
            append("\"tag:re:^")
            name.codePoints().forEachOrdered { cp ->
                if (Character.isLetterOrDigit(cp) || cp == '_'.code || cp == ':'.code) appendCodePoint(cp)
                else append("\\x{").append(cp.toString(16)).append('}')
            }
            append("$\" ")
        }
    }

    override fun next(): Card? {
        for (state in listOf("is:due", "is:new")) {
            val query = "$scope$state -is:suspended -is:buried"
            val ids = call("findCards", mapOf("query" to query))
            for (value in ids) {
                val id = value.cardId()
                val info = call("cardsInfo", mapOf("cards" to listOf(id))).singleOrNull()
                    ?.takeIf { it.isJsonObject }?.asJsonObject ?: invalid()
                if (info.get("cardId")?.cardId() != id) invalid()
                val front = plainText(info.get("question").requiredText())
                val back = plainText(info.get("answer").requiredText(), answer = true)
                if (front.isNotEmpty() && back.isNotEmpty()) return Card(id.toString(), front, back)
            }
        }
        return null
    }

    override fun grade(card: Card, rating: Rating) {
        val id = card.id.toLongOrNull()?.takeIf { it > 0 } ?: throw IOException("Invalid card ID")
        val answer = mapOf("cardId" to id, "ease" to rating.ease)
        val result = call("answerCards", mapOf("answers" to listOf(answer))).singleOrNull()
        if (result == null || !result.isJsonPrimitive || !result.asJsonPrimitive.isBoolean || !result.asBoolean) {
            throw IOException("AnkiConnect did not confirm the grade")
        }
    }

    private fun call(action: String, params: Map<String, Any>): JsonArray {
        val body = gson.toJson(mapOf("action" to action, "version" to 6, "params" to params))
        val request = HttpRequest.newBuilder(endpoint)
            .header("Content-Type", "application/json; charset=utf-8")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()
        val pending = client.sendAsync(request, HttpResponse.BodyHandlers.ofString(Charsets.UTF_8))
        val response = try {
            // Bound the entire exchange, including a stalled response body.
            pending.get(5, TimeUnit.SECONDS)
        } catch (_: TimeoutException) {
            pending.cancel(true)
            throw IOException("AnkiConnect timed out")
        } catch (_: InterruptedException) {
            pending.cancel(true)
            Thread.currentThread().interrupt()
            throw IOException("AnkiConnect interrupted")
        } catch (_: ExecutionException) {
            throw IOException("AnkiConnect unavailable")
        }
        if (response.statusCode() != 200) throw IOException("AnkiConnect HTTP ${response.statusCode()}")
        // Neither server errors nor parser exceptions are safe to include in logs.
        val envelope = try {
            JsonParser.parseString(response.body()).asJsonObject
        } catch (_: RuntimeException) {
            invalid()
        }
        if (envelope.get("error")?.isJsonNull != true) throw IOException("AnkiConnect failed: $action")
        return envelope.get("result")?.takeIf { it.isJsonArray }?.asJsonArray ?: invalid()
    }

    private fun JsonElement.cardId(): Long {
        if (!isJsonPrimitive || !asJsonPrimitive.isNumber) invalid()
        return asString.toLongOrNull()?.takeIf { it > 0 } ?: invalid()
    }

    private fun JsonElement?.requiredText(): String =
        if (this != null && isJsonPrimitive && asJsonPrimitive.isString) asString else invalid()

    private fun invalid(): Nothing = throw IOException("Invalid AnkiConnect response")

    private companion object {
        val gson = Gson()
        val client: HttpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .proxy(HttpClient.Builder.NO_PROXY)
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(2))
            .build()

        val hidden = Regex("""(?is)<(style|script)\b[^>]*>.*?</\1\s*>|\[sound:[^\]]*]""")
        val whitespace = Regex("""[\s\p{Z}]+""")

        // ParserDelegator decodes character references without loading linked resources.
        fun plainText(html: String, answer: Boolean = false): String {
            val out = StringBuilder()
            val callback = object : HTMLEditorKit.ParserCallback() {
                override fun handleText(data: CharArray, pos: Int) {
                    out.append(data)
                }

                override fun handleStartTag(t: HTML.Tag, a: MutableAttributeSet, pos: Int) {
                    if (t.isBlock) out.append(' ')
                }

                override fun handleEndTag(t: HTML.Tag, pos: Int) {
                    if (t.isBlock) out.append(' ')
                }

                override fun handleSimpleTag(t: HTML.Tag, a: MutableAttributeSet, pos: Int) {
                    if (answer && t == HTML.Tag.HR && a.getAttribute(HTML.Attribute.ID) == "answer") {
                        out.setLength(0)
                    }
                    if (t == HTML.Tag.BR || t == HTML.Tag.HR) out.append(' ')
                }
            }
            ParserDelegator().parse(StringReader(hidden.replace(html, "")), callback, true)
            return whitespace.replace(out, " ").trim()
        }
    }
}

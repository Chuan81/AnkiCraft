package io.github.chuan81.ankicraft.review

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch

class AnkiConnectSourceTest {
    private val requests = CopyOnWriteArrayList<JsonObject>()
    private val replies = ConcurrentLinkedQueue<String>()
    private val release = CountDownLatch(1)
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { exchange ->
            exchange.use {
                val json = it.requestBody.bufferedReader().readText()
                requests.add(JsonParser.parseString(json).asJsonObject)
                val reply = replies.poll() ?: "unexpected"
                val bytes = reply.toByteArray()
                if (reply == "redirect") it.responseHeaders.add("Location", "/other")
                it.sendResponseHeaders(if (reply == "redirect") 307 else 200, bytes.size.toLong())
                if (reply == "stall") release.await() else it.responseBody.write(bytes)
            }
        }
        start()
    }
    private val source = AnkiConnectSource("", server.address.port)

    @AfterEach
    fun stopServer() {
        release.countDown()
        server.stop(0)
    }

    private fun result(value: String) {
        replies.add("""{"result":$value,"error":null}""")
    }

    private fun params(index: Int, action: String): JsonObject {
        val request = requests[index]
        assertEquals(6, request["version"].asInt)
        assertEquals(action, request["action"].asString)
        return request.getAsJsonObject("params")
    }

    @Test
    fun dueCardUsesRenderedTextAndEscapedDeck() {
        val scoped = AnkiConnectSource("A \"B\"_*", server.address.port)
        result("[1498938915662,2]")
        result("""[{"cardId":1498938915662,
            "question":"<style>hidden</style>你<br>好 &amp; &#65;[sound:x.mp3]",
            "answer":"你 好<hr id='answer'><script>hidden</script><b>Hi</b>&nbsp;there"}]""")
        assertEquals(Card("1498938915662", "你 好 & A", "Hi there"), scoped.next())
        assertEquals(
            """"deck:A \"B\"\_\*" is:due -is:suspended -is:buried""",
            params(0, "findCards")["query"].asString
        )
        assertEquals("[1498938915662]", params(1, "cardsInfo")["cards"].toString())
        assertEquals(2, requests.size)
    }

    @Test
    fun exactTagAndDeckApplyToBothSearches() {
        val scoped = AnkiConnectSource("My_Deck", server.address.port, " 学习::a_\"\\.*(x)|🚀 ")
        result("[]")
        result("[42]")
        result("""[{"cardId":42,"question":"Q","answer":"A"}]""")
        assertEquals(Card("42", "Q", "A"), scoped.next())
        val scope = """"deck:My\_Deck" "tag:re:^学习::a_\x{22}\x{5c}\x{2e}\x{2a}\x{28}x\x{29}\x{7c}\x{1f680}$" """
        for ((index, state) in listOf("due", "new").withIndex()) {
            assertEquals(scope + "is:$state -is:suspended -is:buried",
                params(index, "findCards")["query"].asString)
        }
    }

    @Test
    fun tagWithoutDeckTreatsReservedNameLiterally() {
        result("[]")
        result("[]")
        assertNull(AnkiConnectSource("", server.address.port, "none").next())
        assertEquals(""""tag:re:^none$" is:due -is:suspended -is:buried""",
            params(0, "findCards")["query"].asString)
    }

    @Test
    fun rejectsMultipleTagsBeforeMakingRequests() {
        for (invalid in listOf("one two", "x\" or is:new", "a\nb", "a\u0000b")) {
            assertThrows(IllegalArgumentException::class.java) {
                AnkiConnectSource("", server.address.port, invalid).next()
            }
        }
        assertTrue(requests.isEmpty())
    }

    @Test
    fun emptyDeckIncludesNewCardsAcrossAllDecks() {
        result("[]")
        result("[42]")
        result("""[{"cardId":42,"question":"Q","answer":"A"}]""")
        assertEquals(Card("42", "Q", "A"), source.next())
        assertEquals("is:due -is:suspended -is:buried", params(0, "findCards")["query"].asString)
        assertEquals("is:new -is:suspended -is:buried", params(1, "findCards")["query"].asString)
        result("[]")
        result("[]")
        assertNull(source.next())
    }

    @Test
    fun gradesSendOnlyNumericIdAndEase() {
        Rating.entries.forEachIndexed { i, rating ->
            result("[true]")
            source.grade(Card("1498938915662", "private", "private"), rating)
            val expected = JsonParser.parseString("""{"answers":[{"cardId":1498938915662,"ease":${i + 1}}]}""")
            assertEquals(expected, params(i, "answerCards"))
            assertFalse(requests[i].toString().contains("private"))
        }
    }

    @Test
    fun failuresNeitherExposeContentNorRetry() {
        result("[false]")
        result("""["true"]""")
        replies.add("""{"result":[true],"error":"private"}""")
        replies.add("private invalid json")
        replies.add("redirect")
        repeat(5) {
            val ex = assertThrows(IOException::class.java) {
                source.grade(Card("42", "private", "private"), Rating.GOOD)
            }
            assertFalse(ex.stackTraceToString().contains("private"))
        }
        assertEquals(5, requests.size)
    }

    @Test
    fun rejectsMismatchedCard() {
        result("[42]")
        result("""[{"cardId":43,"question":"Q","answer":"A"}]""")
        assertThrows(IOException::class.java) { source.next() }
    }

    @Test
    @org.junit.jupiter.api.Timeout(12)
    fun stalledBodyTimesOut() {
        replies.add("stall")
        val ex = assertThrows(IOException::class.java) { source.next() }
        assertTrue(ex.message.orEmpty().contains("timed out"))
    }
}

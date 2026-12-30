package io.github.chuan81.ankicraft.review

/** Session-only copies of the latest successfully graded difficult cards. */
internal class RetryDeck {
    private val cards = linkedMapOf<String, Card>()

    fun record(card: Card, rating: Rating) {
        cards.remove(card.id)
        if (rating != Rating.AGAIN && rating != Rating.HARD) return
        cards[card.id] = card
        if (cards.size > 32) cards.remove(cards.keys.first())
    }

    fun snapshot(): List<Card> = cards.values.reversed()

    fun clear() = cards.clear()
}

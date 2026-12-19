package com.example.game

object GameRules {
    const val TARGET_SCORE_CLASSIC = 100

    /**
     * Standard 19-hand schedule for Modern (Up & Down): 10 down to 1 and back up to 10.
     */
    val MODERN_HAND_SCHEDULE: List<Int> =
        (10 downTo 1).toList() + (2..10).toList()

    fun cardsForHand(mode: GameMode, handNumber: Int, isTieBreaker: Boolean): Int {
        return when (mode) {
            GameMode.CLASSIC_1930 -> 13
            GameMode.MODERN_UP_DOWN -> {
                if (isTieBreaker) 10
                else MODERN_HAND_SCHEDULE.getOrElse(handNumber - 1) { 10 }
            }
        }
    }

    fun sortHand(cards: List<Card>): List<Card> {
        return cards.sortedWith(
            compareBy<Card> { it.suit.sortOrder }
                .thenByDescending { it.rank.value }
        )
    }

    fun legalMoves(hand: List<Card>, currentTrick: List<PlayedCard>): List<Card> {
        if (hand.isEmpty()) return emptyList()
        val ledSuit = currentTrick.firstOrNull()?.card?.suit ?: return hand
        val following = hand.filter { it.suit == ledSuit }
        return following.ifEmpty { hand }
    }

    fun trickWinner(trick: List<PlayedCard>, trumpSuit: Suit): PlayedCard {
        require(trick.isNotEmpty()) { "Cannot evaluate an empty trick" }
        val ledSuit = trick.first().card.suit
        var best = trick.first()
        for (i in 1 until trick.size) {
            val candidate = trick[i]
            if (beats(candidate.card, best.card, ledSuit, trumpSuit)) {
                best = candidate
            }
        }
        return best
    }

    fun beats(candidate: Card, currentBest: Card, ledSuit: Suit, trumpSuit: Suit): Boolean {
        val candTrump = candidate.suit == trumpSuit
        val bestTrump = currentBest.suit == trumpSuit
        if (candTrump && !bestTrump) return true
        if (!candTrump && bestTrump) return false
        if (candTrump && bestTrump) return candidate.rank.value > currentBest.rank.value

        val candLed = candidate.suit == ledSuit
        val bestLed = currentBest.suit == ledSuit
        if (candLed && !bestLed) return true
        if (!candLed && bestLed) return false
        if (candLed && bestLed) return candidate.rank.value > currentBest.rank.value
        return false
    }

    fun scoreForHand(bid: Int, tricksWon: Int): Int {
        return tricksWon + if (tricksWon == bid) 10 else 0
    }

    fun isGameOver(
        mode: GameMode,
        handNumber: Int,
        isTieBreaker: Boolean,
        totalScores: Map<Seat, Int>
    ): Pair<Boolean, Boolean> {
        // Returns (gameOver, needsTieBreaker)
        return when (mode) {
            GameMode.CLASSIC_1930 -> {
                val maxScore = totalScores.values.maxOrNull() ?: 0
                if (maxScore >= TARGET_SCORE_CLASSIC) {
                    val leaders = Seat.entries.filter { (totalScores[it] ?: 0) == maxScore }
                    if (leaders.size == 1) true to false else false to true
                } else {
                    false to false
                }
            }
            GameMode.MODERN_UP_DOWN -> {
                if (handNumber >= MODERN_HAND_SCHEDULE.size || isTieBreaker) {
                    val maxScore = totalScores.values.maxOrNull() ?: 0
                    val leaders = Seat.entries.filter { (totalScores[it] ?: 0) == maxScore }
                    if (leaders.size == 1) true to false else false to true
                } else {
                    false to false
                }
            }
        }
    }

    fun winnersFromScores(totalScores: Map<Seat, Int>): List<Seat> {
        val max = totalScores.values.maxOrNull() ?: 0
        return Seat.entries.filter { (totalScores[it] ?: 0) == max }
    }
}

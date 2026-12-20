package com.example

import com.example.game.BotAI
import com.example.game.BotDifficulty
import com.example.game.Card
import com.example.game.CryptoDeck
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameRules
import com.example.game.GameUiState
import com.example.game.PlayedCard
import com.example.game.Seat
import org.junit.Assert.assertTrue
import org.junit.Test

class BotStrengthTest {

    private data class SimResult(
        val avgScorePerHand: Map<BotDifficulty, Double>,
        val exactRate: Map<BotDifficulty, Double>,
        val avgBidPerHand: Map<BotDifficulty, Double>,
        val avgTricksPerHand: Map<BotDifficulty, Double>,
        val matchWins: Map<BotDifficulty, Int>,
        val matchCount: Int
    )

    private fun runSimulation(handSizes: List<Int>, matchCount: Int): SimResult {
        val scoreSums = BotDifficulty.entries.associateWith { 0.0 }.toMutableMap()
        val exactSums = BotDifficulty.entries.associateWith { 0 }.toMutableMap()
        val bidSums = BotDifficulty.entries.associateWith { 0.0 }.toMutableMap()
        val tricksSums = BotDifficulty.entries.associateWith { 0.0 }.toMutableMap()
        val handCounts = BotDifficulty.entries.associateWith { 0 }.toMutableMap()
        val matchWins = BotDifficulty.entries.associateWith { 0 }.toMutableMap()

        val levels = listOf(BotDifficulty.EASY, BotDifficulty.MEDIUM, BotDifficulty.HARD)

        for (m in 0 until matchCount) {
            // 4 seats: 1 Easy, 1 Medium, 1 Hard, 1 rotating extra so seat bias averages out
            val extra = levels[m % 3]
            val seatsMap = mapOf(
                Seat.SOUTH to levels[(m + 0) % 3],
                Seat.WEST to levels[(m + 1) % 3],
                Seat.NORTH to levels[(m + 2) % 3],
                Seat.EAST to extra
            )
            val totalScores = Seat.entries.associateWith { 0 }.toMutableMap()

            handSizes.forEachIndexed { hIdx, cardsEach ->
                val deck = CryptoDeck.shuffleFisherYates()
                val dealer = Seat.fromIndex((m + hIdx) % 4)
                val hands = Seat.entries.associateWith { mutableListOf<Card>() }.toMutableMap()
                var cursor = 0
                var seat = dealer.next()
                repeat(cardsEach * 4) {
                    hands[seat]!!.add(deck[cursor++])
                    seat = seat.next()
                }
                val trumpCard = if (cursor < deck.size) {
                    deck[cursor]
                } else {
                    hands[dealer]!!.last().copy(isExposedTrump = true).also { exposed ->
                        hands[dealer]!![hands[dealer]!!.lastIndex] = exposed
                    }
                }
                val trump = trumpCard.suit
                val mode = if (cardsEach == 13) GameMode.CLASSIC_1930 else GameMode.MODERN_UP_DOWN

                var state = GameUiState(
                    phase = GamePhase.BIDDING,
                    mode = mode,
                    difficulty = BotDifficulty.MIXED,
                    seatDifficulties = seatsMap,
                    handNumber = hIdx + 1,
                    cardsInHand = cardsEach,
                    dealer = dealer,
                    currentTurn = dealer.next(),
                    trickLeader = dealer.next(),
                    trumpSuit = trump,
                    trumpCard = trumpCard,
                    hands = hands.mapValues { GameRules.sortHand(it.value) },
                    bids = emptyMap(),
                    tricksWon = Seat.entries.associateWith { 0 }
                )

                // Bidding phase
                val bids = mutableMapOf<Seat, Int>()
                var bidTurn = dealer.next()
                repeat(4) {
                    state = state.copy(currentTurn = bidTurn, bids = bids.toMap())
                    val (bid, _) = BotAI.chooseBid(
                        state = state,
                        seat = bidTurn,
                        hand = state.hands[bidTurn]!!,
                        forbiddenBid = state.forbiddenBidForCurrentSeat
                    )
                    bids[bidTurn] = bid
                    bidTurn = bidTurn.next()
                }

                // Playing phase
                var leader = dealer.next()
                val won = Seat.entries.associateWith { 0 }.toMutableMap()
                val played = mutableListOf<Card>()
                val voids = Seat.entries.associateWith { mutableSetOf<com.example.game.Suit>() }.toMutableMap()

                repeat(cardsEach) {
                    val trick = mutableListOf<PlayedCard>()
                    var turn = leader
                    repeat(4) {
                        state = state.copy(
                            phase = GamePhase.PLAYING,
                            currentTurn = turn,
                            trickLeader = leader,
                            bids = bids.toMap(),
                            tricksWon = won.toMap(),
                            currentTrick = trick.toList(),
                            playedCardsHistory = played.toList(),
                            voidSuits = voids.mapValues { it.value.toSet() }
                        )
                        val (card, _) = BotAI.chooseCard(state, turn, state.hands[turn]!!)
                        val ledSuit = trick.firstOrNull()?.card?.suit
                        if (ledSuit != null && card.suit != ledSuit) {
                            voids[turn]!!.add(ledSuit)
                        }
                        trick.add(PlayedCard(turn, card))
                        played.add(card)
                        hands[turn]!!.remove(card)
                        state = state.copy(hands = hands.mapValues { it.value.toList() })
                        turn = turn.next()
                    }
                    val winner = GameRules.trickWinner(trick, trump).seat
                    won[winner] = won[winner]!! + 1
                    leader = winner
                }

                // Score hand
                Seat.entries.forEach { s ->
                    val diff = seatsMap[s]!!
                    val b = bids[s]!!
                    val w = won[s]!!
                    val pts = GameRules.scoreForHand(b, w)
                    totalScores[s] = totalScores[s]!! + pts
                    scoreSums[diff] = scoreSums[diff]!! + pts
                    bidSums[diff] = bidSums[diff]!! + b
                    tricksSums[diff] = tricksSums[diff]!! + w
                    if (b == w) exactSums[diff] = exactSums[diff]!! + 1
                    handCounts[diff] = handCounts[diff]!! + 1
                }
            }

            val topScore = totalScores.values.maxOrNull() ?: 0
            totalScores.filter { it.value == topScore }.keys.forEach { winnerSeat ->
                val d = seatsMap[winnerSeat]!!
                matchWins[d] = matchWins[d]!! + 1
            }
        }

        return SimResult(
            avgScorePerHand = levels.associateWith { scoreSums[it]!! / handCounts[it]!!.coerceAtLeast(1) },
            exactRate = levels.associateWith { (exactSums[it]!!.toDouble() * 100.0) / handCounts[it]!!.coerceAtLeast(1) },
            avgBidPerHand = levels.associateWith { bidSums[it]!! / handCounts[it]!!.coerceAtLeast(1) },
            avgTricksPerHand = levels.associateWith { tricksSums[it]!! / handCounts[it]!!.coerceAtLeast(1) },
            matchWins = levels.associateWith { matchWins[it]!! },
            matchCount = matchCount
        )
    }

    @Test
    fun printBotStrengthComparison() {
        val modern = runSimulation(handSizes = listOf(10, 7, 5, 3, 6), matchCount = 24)
        println("=== MODERN BOT BENCHMARK (24 matches x 5 hands = 120 hands) ===")
        for (diff in listOf(BotDifficulty.EASY, BotDifficulty.MEDIUM, BotDifficulty.HARD)) {
            println(
                "${diff.label.padEnd(7)} | avgPts=${"%.2f".format(modern.avgScorePerHand[diff])} | " +
                    "exact=${"%.1f".format(modern.exactRate[diff])}% | " +
                    "bid=${"%.2f".format(modern.avgBidPerHand[diff])} | " +
                    "won=${"%.2f".format(modern.avgTricksPerHand[diff])} | " +
                    "wins=${modern.matchWins[diff]}/${modern.matchCount}"
            )
        }
        val classic = runSimulation(handSizes = listOf(13, 13, 13), matchCount = 12)
        println("=== CLASSIC 13-CARD BOT BENCHMARK (12 matches x 3 hands = 36 hands) ===")
        for (diff in listOf(BotDifficulty.EASY, BotDifficulty.MEDIUM, BotDifficulty.HARD)) {
            println(
                "${diff.label.padEnd(7)} | avgPts=${"%.2f".format(classic.avgScorePerHand[diff])} | " +
                    "exact=${"%.1f".format(classic.exactRate[diff])}% | " +
                    "bid=${"%.2f".format(classic.avgBidPerHand[diff])} | " +
                    "won=${"%.2f".format(classic.avgTricksPerHand[diff])} | " +
                    "wins=${classic.matchWins[diff]}/${classic.matchCount}"
            )
        }
        assertTrue(modern.avgScorePerHand[BotDifficulty.HARD]!! > modern.avgScorePerHand[BotDifficulty.EASY]!!)
        assertTrue(classic.avgScorePerHand[BotDifficulty.HARD]!! > classic.avgScorePerHand[BotDifficulty.MEDIUM]!!)
    }
}

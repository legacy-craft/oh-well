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
import com.example.game.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchInvariantSimulationTest {

    private data class SimSummary(
        val mode: GameMode,
        val matches: Int,
        val totalHands: Int,
        val totalTricks: Int,
        val tieBreakers: Int,
        val minHandPoints: Int,
        val maxHandPoints: Int,
        val distinctPointSums: Int,
        val exactCountsDist: Map<Int, Int>,
        val totalPlayerTurns: Int,
        val forcedBeforeLastTrick: Int,
        val forcedLastTrick: Int,
        val hookViolations: Int,
        val scoreViolations: Int,
        val trickSumViolations: Int,
        val cardViolations: Int
    )

    private fun simulateMatches(
        mode: GameMode,
        matchCount: Int,
        seatDifficulties: Map<Seat, BotDifficulty>
    ): SimSummary {
        var totalHands = 0
        var totalTricks = 0
        var tieBreakers = 0
        var minHandPts = Int.MAX_VALUE
        var maxHandPts = Int.MIN_VALUE
        val pointSumsSeen = mutableSetOf<Int>()
        val exactDist = mutableMapOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0)
        var totalPlayerTurns = 0
        var forcedBeforeLastTrick = 0
        var forcedLastTrick = 0
        var hookViolations = 0
        var scoreViolations = 0
        var trickSumViolations = 0
        var cardViolations = 0

        for (m in 0 until matchCount) {
            val totalScores = Seat.entries.associateWith { 0 }.toMutableMap()
            val historyPts = Seat.entries.associateWith { 0 }.toMutableMap()
            var handNumber = 1
            var dealer = Seat.fromIndex(m % 4)
            var isTieBreaker = false
            var done = false

            while (!done) {
                totalHands++
                if (isTieBreaker) tieBreakers++
                val cardsEach = GameRules.cardsForHand(mode, handNumber, isTieBreaker)
                val deck = CryptoDeck.shuffleFisherYates()
                val cutIdx = 8 + CryptoDeck.nextInt(37)
                val cutDeck = deck.drop(cutIdx) + deck.take(cutIdx)

                val hands = Seat.entries.associateWith { mutableListOf<Card>() }.toMutableMap()
                var cursor = 0
                var seat = dealer.next()
                repeat(cardsEach * 4) {
                    hands[seat]!!.add(cutDeck[cursor++])
                    seat = seat.next()
                }

                // Check deck uniqueness invariant
                val allDealt = hands.values.flatten()
                if (allDealt.size != cardsEach * 4 || allDealt.toSet().size != cardsEach * 4) {
                    cardViolations++
                }

                val trumpCard: Card
                val trumpSuit: Suit
                if (mode == GameMode.CLASSIC_1930) {
                    val dealerHand = hands[dealer]!!
                    val exposed = dealerHand.last().copy(isExposedTrump = true)
                    dealerHand[dealerHand.lastIndex] = exposed
                    trumpCard = exposed
                    trumpSuit = exposed.suit
                } else {
                    trumpCard = cutDeck[cursor]
                    trumpSuit = trumpCard.suit
                    if (trumpCard in allDealt.toSet()) cardViolations++
                }

                var state = GameUiState(
                    phase = GamePhase.BIDDING,
                    mode = mode,
                    difficulty = BotDifficulty.MIXED,
                    seatDifficulties = seatDifficulties,
                    handNumber = handNumber,
                    cardsInHand = cardsEach,
                    isTieBreaker = isTieBreaker,
                    dealer = dealer,
                    currentTurn = dealer.next(),
                    trickLeader = dealer.next(),
                    trumpSuit = trumpSuit,
                    trumpCard = trumpCard,
                    hands = hands.mapValues { GameRules.sortHand(it.value) },
                    bids = emptyMap(),
                    tricksWon = Seat.entries.associateWith { 0 }
                )

                // Bidding
                val bids = mutableMapOf<Seat, Int>()
                var bidTurn = dealer.next()
                repeat(4) {
                    state = state.copy(currentTurn = bidTurn, bids = bids.toMap())
                    val forbidden = state.forbiddenBidForCurrentSeat
                    val (bid, _) = BotAI.chooseBid(state, bidTurn, state.hands[bidTurn]!!, forbidden)
                    if (bid !in 0..cardsEach || (forbidden != null && bid == forbidden)) {
                        hookViolations++
                    }
                    bids[bidTurn] = bid
                    bidTurn = bidTurn.next()
                }

                if (mode == GameMode.MODERN_UP_DOWN && bids.values.sum() == cardsEach) {
                    hookViolations++
                }

                // Playing
                var leader = dealer.next()
                val won = Seat.entries.associateWith { 0 }.toMutableMap()
                val played = mutableListOf<Card>()
                val voids = Seat.entries.associateWith { mutableSetOf<Suit>() }.toMutableMap()

                for (tIdx in 0 until cardsEach) {
                    totalTricks++
                    val trick = mutableListOf<PlayedCard>()
                    var turn = leader
                    repeat(4) {
                        val currentHand = hands[turn]!!
                        val legal = GameRules.legalMoves(currentHand, trick)
                        totalPlayerTurns++
                        if (legal.size == 1) {
                            if (tIdx == cardsEach - 1) forcedLastTrick++ else forcedBeforeLastTrick++
                        }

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
                        if (card !in legal || card in played) {
                            cardViolations++
                        }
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
                    val winner = GameRules.trickWinner(trick, trumpSuit).seat
                    won[winner] = won[winner]!! + 1
                    leader = winner
                }

                // Verify hand end invariants
                if (won.values.sum() != cardsEach) trickSumViolations++
                if (hands.values.any { it.isNotEmpty() }) cardViolations++

                var handPtsSum = 0
                var exactCount = 0
                Seat.entries.forEach { s ->
                    val b = bids[s]!!
                    val w = won[s]!!
                    val pts = GameRules.scoreForHand(b, w)
                    handPtsSum += pts
                    if (b == w) exactCount++
                    totalScores[s] = totalScores[s]!! + pts
                    historyPts[s] = historyPts[s]!! + pts
                    if (totalScores[s] != historyPts[s]) scoreViolations++
                }

                val expectedPts = cardsEach + 10 * exactCount
                if (handPtsSum != expectedPts) scoreViolations++
                if (handPtsSum % 10 != cardsEach % 10) scoreViolations++
                if (mode == GameMode.MODERN_UP_DOWN && exactCount > 3) hookViolations++

                minHandPts = minOf(minHandPts, handPtsSum)
                maxHandPts = maxOf(maxHandPts, handPtsSum)
                pointSumsSeen.add(handPtsSum)
                exactDist[exactCount] = (exactDist[exactCount] ?: 0) + 1

                val (isOver, needsTie) = GameRules.isGameOver(mode, handNumber, isTieBreaker, totalScores)
                if (isOver) {
                    done = true
                } else {
                    handNumber++
                    dealer = dealer.next()
                    isTieBreaker = needsTie
                }

                // Safety guard against runaway loop
                if (handNumber > 40) break
            }
        }

        return SimSummary(
            mode = mode,
            matches = matchCount,
            totalHands = totalHands,
            totalTricks = totalTricks,
            tieBreakers = tieBreakers,
            minHandPoints = minHandPts,
            maxHandPoints = maxHandPts,
            distinctPointSums = pointSumsSeen.size,
            exactCountsDist = exactDist,
            totalPlayerTurns = totalPlayerTurns,
            forcedBeforeLastTrick = forcedBeforeLastTrick,
            forcedLastTrick = forcedLastTrick,
            hookViolations = hookViolations,
            scoreViolations = scoreViolations,
            trickSumViolations = trickSumViolations,
            cardViolations = cardViolations
        )
    }

    @Test
    fun simulateClassicAndModernInvariants() {
        val fastMix = mapOf(
            Seat.SOUTH to BotDifficulty.MEDIUM,
            Seat.WEST to BotDifficulty.EASY,
            Seat.NORTH to BotDifficulty.MEDIUM,
            Seat.EAST to BotDifficulty.EASY
        )
        val hardMix = mapOf(
            Seat.SOUTH to BotDifficulty.HARD,
            Seat.WEST to BotDifficulty.MEDIUM,
            Seat.NORTH to BotDifficulty.HARD,
            Seat.EAST to BotDifficulty.EASY
        )

        val classic = simulateMatches(GameMode.CLASSIC_1930, matchCount = 50, seatDifficulties = fastMix)
        val modern = simulateMatches(GameMode.MODERN_UP_DOWN, matchCount = 50, seatDifficulties = fastMix)
        val classicHard = simulateMatches(GameMode.CLASSIC_1930, matchCount = 3, seatDifficulties = hardMix)
        val modernHard = simulateMatches(GameMode.MODERN_UP_DOWN, matchCount = 2, seatDifficulties = hardMix)

        listOf(
            "CLASSIC 50 (Easy/Med)" to classic,
            "MODERN 50 (Easy/Med)" to modern,
            "CLASSIC 3 (w/ Hard)" to classicHard,
            "MODERN 2 (w/ Hard)" to modernHard
        ).forEach { (label, s) ->
            val forcedTotal = s.forcedBeforeLastTrick + s.forcedLastTrick
            val forcedBeforePct = (s.forcedBeforeLastTrick * 100.0) / s.totalPlayerTurns.coerceAtLeast(1)
            val forcedAllPct = (forcedTotal * 100.0) / s.totalPlayerTurns.coerceAtLeast(1)
            println(
                "[$label] matches=${s.matches} hands=${s.totalHands} tricks=${s.totalTricks} tieBreaks=${s.tieBreakers} | " +
                    "handPts=${s.minHandPoints}..${s.maxHandPoints} (${s.distinctPointSums} distinct) | " +
                    "exactDist=${s.exactCountsDist} | " +
                    "forcedBeforeLast=${s.forcedBeforeLastTrick}/${s.totalPlayerTurns} (${"%.1f".format(forcedBeforePct)}%) | " +
                    "forcedAll=${forcedTotal}/${s.totalPlayerTurns} (${"%.1f".format(forcedAllPct)}%) | " +
                    "violations(hook=${s.hookViolations}, score=${s.scoreViolations}, trickSum=${s.trickSumViolations}, card=${s.cardViolations})"
            )

            assertEquals("$label hook violations", 0, s.hookViolations)
            assertEquals("$label score violations", 0, s.scoreViolations)
            assertEquals("$label trick sum violations", 0, s.trickSumViolations)
            assertEquals("$label card violations", 0, s.cardViolations)
            assertNotEquals("$label should have hands", 0, s.totalHands)
        }

        assertEquals(0, modern.exactCountsDist[4])
        assertTrue(classic.distinctPointSums >= 3)
        assertTrue(modern.distinctPointSums >= 15)
    }
}

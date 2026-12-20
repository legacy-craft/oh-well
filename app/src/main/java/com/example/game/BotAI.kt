package com.example.game

import kotlin.math.abs
import kotlin.random.Random

/**
 * Offline bot AI with three selectable skill levels:
 * - EASY: Basic high-card & trump heuristic.
 * - MEDIUM: Counts remaining trumps, tracks voids, manages low discards to avoid unwanted tricks.
 * - HARD: Genuine Monte Carlo determinization with 240 iterations over unknown cards.
 */
object BotAI {
    const val MONTE_CARLO_ITERATIONS = 240

    fun chooseBid(
        state: GameUiState,
        seat: Seat,
        hand: List<Card>,
        forbiddenBid: Int?
    ): Pair<Int, BotDiagnosticInfo> {
        val allowedBids = (0..state.cardsInHand).filter { it != forbiddenBid }
        val effectiveDifficulty = state.difficultyForSeat(seat)
        return when (effectiveDifficulty) {
            BotDifficulty.EASY -> {
                val est = estimateTricksHeuristic(hand, state.trumpSuit, simple = true)
                val chosen = allowedBids.minByOrNull { abs(it - est) } ?: allowedBids.first()
                chosen to BotDiagnosticInfo(
                    seat = seat,
                    lastActionNote = "Easy heuristic bid ≈ ${"%.1f".format(est)} → $chosen"
                )
            }
            BotDifficulty.MEDIUM, BotDifficulty.MIXED -> {
                val est = estimateTricksMedium(hand, state.trumpSuit, state.cardsInHand)
                val chosen = allowedBids.minByOrNull { abs(it - est) } ?: allowedBids.first()
                chosen to BotDiagnosticInfo(
                    seat = seat,
                    lastActionNote = "Medium bid ≈ ${"%.2f".format(est)} → $chosen"
                )
            }
            BotDifficulty.HARD -> {
                val mcResult = monteCarloBid(state, seat, hand, allowedBids, MONTE_CARLO_ITERATIONS)
                mcResult.chosenBid to BotDiagnosticInfo(
                    seat = seat,
                    bidEstimate = mcResult,
                    lastActionNote = "MC(${mcResult.iterations}) E[tricks]=${"%.2f".format(mcResult.expectedTricks)} → Bid ${mcResult.chosenBid}"
                )
            }
        }
    }

    fun chooseCard(
        state: GameUiState,
        seat: Seat,
        hand: List<Card>
    ): Pair<Card, BotDiagnosticInfo> {
        val legal = GameRules.legalMoves(hand, state.currentTrick)
        if (legal.size == 1) {
            val only = legal.first()
            return only to BotDiagnosticInfo(
                seat = seat,
                lastActionNote = "Forced play: ${only.id}"
            )
        }
        val effectiveDifficulty = state.difficultyForSeat(seat)
        return when (effectiveDifficulty) {
            BotDifficulty.EASY -> {
                val card = chooseCardEasy(state, seat, legal)
                card to BotDiagnosticInfo(
                    seat = seat,
                    lastActionNote = "Easy play: ${card.id}"
                )
            }
            BotDifficulty.MEDIUM, BotDifficulty.MIXED -> {
                val card = chooseCardMedium(state, seat, hand, legal)
                card to BotDiagnosticInfo(
                    seat = seat,
                    lastActionNote = "Medium play: ${card.id}"
                )
            }
            BotDifficulty.HARD -> {
                val (card, estimates) = monteCarloPlay(state, seat, hand, legal, MONTE_CARLO_ITERATIONS)
                val best = estimates.firstOrNull()
                card to BotDiagnosticInfo(
                    seat = seat,
                    playEstimates = estimates,
                    lastActionNote = if (best != null) {
                        "MC($MONTE_CARLO_ITERATIONS) ${card.id} EV=${"%.2f".format(best.expectedScore)}"
                    } else {
                        "MC play: ${card.id}"
                    }
                )
            }
        }
    }

    // ---- EASY ----
    private fun estimateTricksHeuristic(hand: List<Card>, trump: Suit, simple: Boolean): Double {
        var score = 0.0
        for (card in hand) {
            if (card.suit == trump) {
                score += when {
                    card.rank.value >= 13 -> 0.85
                    card.rank.value >= 11 -> 0.55
                    card.rank.value >= 8 -> 0.35
                    else -> 0.2
                }
            } else if (card.rank == Rank.ACE) {
                score += 0.7
            } else if (card.rank == Rank.KING) {
                score += if (simple) 0.45 else 0.5
            } else if (card.rank == Rank.QUEEN && !simple) {
                score += 0.2
            }
        }
        return score.coerceIn(0.0, hand.size.toDouble())
    }

    private fun chooseCardEasy(state: GameUiState, seat: Seat, legal: List<Card>): Card {
        val bid = state.bids[seat] ?: 0
        val won = state.tricksWon[seat] ?: 0
        val needed = bid - won
        val sortedByPower = legal.sortedBy { cardStrength(it, state.trumpSuit, state.currentTrick.firstOrNull()?.card?.suit) }
        // Beginner play: tries to play high when needing tricks, low otherwise (misses duck/bust nuances)
        return if (needed > 0) sortedByPower.last() else sortedByPower.first()
    }

    // ---- MEDIUM ----
    private fun estimateTricksMedium(hand: List<Card>, trump: Suit, cardsInHand: Int): Double {
        val bySuit = hand.groupBy { it.suit }
        var expected = 0.0
        val trumpCount = bySuit[trump]?.size ?: 0

        for (suit in Suit.entries) {
            val cards = bySuit[suit].orEmpty()
            if (suit == trump) {
                for (c in cards) {
                    expected += when {
                        c.rank == Rank.ACE -> 0.96
                        c.rank == Rank.KING -> if (trumpCount >= 2) 0.86 else 0.70
                        c.rank == Rank.QUEEN -> if (trumpCount >= 3) 0.74 else 0.50
                        c.rank == Rank.JACK -> if (trumpCount >= 3) 0.58 else 0.34
                        c.rank.value >= 9 -> if (trumpCount >= 3) 0.44 else 0.24
                        else -> if (trumpCount >= 4) 0.36 else 0.18
                    }
                }
                if (cardsInHand >= 10 && trumpCount >= 5) {
                    expected += (trumpCount - 4) * 0.35
                }
            } else {
                val len = cards.size
                for (c in cards) {
                    expected += when {
                        c.rank == Rank.ACE -> if (len <= 2) 0.88 else if (len <= 4) 0.78 else 0.62
                        c.rank == Rank.KING -> if (len in 2..4) 0.62 else if (len == 1) 0.26 else 0.45
                        c.rank == Rank.QUEEN -> if (len in 3..5) 0.38 else 0.20
                        c.rank == Rank.JACK -> if (len >= 4) 0.18 else 0.06
                        else -> 0.0
                    }
                }
                // Short suit ruffing potential when holding trumps
                if (len == 0 && trumpCount >= 1 && cardsInHand >= 5) {
                    expected += 0.38
                } else if (len == 1 && trumpCount >= 2 && cardsInHand >= 6) {
                    expected += 0.22
                }
            }
        }
        return expected.coerceIn(0.0, cardsInHand.toDouble())
    }

    private fun chooseCardMedium(
        state: GameUiState,
        seat: Seat,
        hand: List<Card>,
        legal: List<Card>
    ): Card {
        val bid = state.bids[seat] ?: 0
        val won = state.tricksWon[seat] ?: 0
        val needed = bid - won
        val alreadyBusted = needed < 0
        val wantToWin = needed > 0 || alreadyBusted
        val trump = state.trumpSuit
        val trick = state.currentTrick
        val ledSuit = trick.firstOrNull()?.card?.suit

        // Count trumps still out in opponents' hands
        val playedSet = state.playedCardsHistory.toSet()
        val myTrumps = hand.count { it.suit == trump }
        val playedTrumps = playedSet.count { it.suit == trump }
        val remainingOppTrumps = (13 - myTrumps - playedTrumps).coerceAtLeast(0)

        if (trick.isEmpty()) {
            // Leading a trick
            return if (!wantToWin) {
                // Exact bid hit (needed == 0): shed lowest safe non-trump to stay under
                val nonTrumps = legal.filter { it.suit != trump }
                (nonTrumps.ifEmpty { legal }).minBy { it.rank.value }
            } else if (remainingOppTrumps == 0) {
                // Cash highest guaranteed winner when no opposing trumps remain
                legal.maxBy { cardStrength(it, trump, it.suit) }
            } else {
                // Cash Ace of non-trump first; otherwise lead from longest side suit or low trump
                val nonTrumpAces = legal.filter { it.suit != trump && it.rank == Rank.ACE }
                if (nonTrumpAces.isNotEmpty()) {
                    nonTrumpAces.first()
                } else if (needed >= hand.size - 1) {
                    legal.maxBy { cardStrength(it, trump, it.suit) }
                } else {
                    val trumps = legal.filter { it.suit == trump }
                    val nonTrumps = legal.filter { it.suit != trump }
                    if (trumps.isNotEmpty() && myTrumps >= 2 && needed > 1) {
                        trumps.maxBy { it.rank.value }
                    } else if (nonTrumps.isNotEmpty()) {
                        nonTrumps.minBy { it.rank.value }
                    } else {
                        legal.minBy { it.rank.value }
                    }
                }
            }
        }

        // Following / discarding
        val currentWinner = GameRules.trickWinner(trick, trump)
        val winningMoves = legal.filter { GameRules.beats(it, currentWinner.card, ledSuit!!, trump) }
        val losingMoves = legal.filterNot { GameRules.beats(it, currentWinner.card, ledSuit!!, trump) }
        val lastToPlay = trick.size == 3

        return if (!wantToWin) {
            // Exact bid already achieved (needed == 0): duck as high as safely possible
            if (losingMoves.isNotEmpty()) {
                val nonTrumpLosses = losingMoves.filter { it.suit != trump }
                val pool = nonTrumpLosses.ifEmpty { losingMoves }
                pool.maxBy { it.rank.value }
            } else {
                // Forced to win — burn lowest winning card if last, or highest non-trump if early
                winningMoves.minBy { cardStrength(it, trump, ledSuit) }
            }
        } else {
            // Need tricks (or already busted and chasing +1 pt each)
            if (winningMoves.isNotEmpty()) {
                if (lastToPlay) {
                    winningMoves.minBy { cardStrength(it, trump, ledSuit) }
                } else {
                    val nonTrumpWins = winningMoves.filter { it.suit != trump }
                    if (nonTrumpWins.isNotEmpty()) {
                        if (nonTrumpWins.any { it.rank == Rank.ACE }) {
                            nonTrumpWins.first { it.rank == Rank.ACE }
                        } else {
                            nonTrumpWins.maxBy { it.rank.value }
                        }
                    } else {
                        // Ruff cheaply rather than slamming Ace of trumps as 2nd player
                        winningMoves.minBy { it.rank.value }
                    }
                }
            } else {
                // Cannot win — discard lowest worthless card (preserve trumps & high side cards)
                val nonTrumps = legal.filter { it.suit != trump }
                (nonTrumps.ifEmpty { legal }).minBy { it.rank.value }
            }
        }
    }

    // ---- HARD (Monte Carlo Determinization >= 200 iterations) ----
    private fun monteCarloBid(
        state: GameUiState,
        seat: Seat,
        hand: List<Card>,
        allowedBids: List<Int>,
        iterations: Int
    ): MonteCarloBidEstimate {
        val trickCounts = IntArray(state.cardsInHand + 1)
        val rng = Random(CryptoDeck.nextInt(Int.MAX_VALUE))
        val trump = state.trumpSuit

        // Build known card pool to exclude
        val knownCards = HashSet<Card>(hand)
        state.playedCardsHistory.forEach { knownCards.add(it) }
        val exposedDealerCard = if (state.mode == GameMode.CLASSIC_1930 &&
            state.dealer != seat &&
            state.trumpCard != null &&
            !knownCards.contains(state.trumpCard)
        ) state.trumpCard else null
        if (exposedDealerCard != null) knownCards.add(exposedDealerCard)

        val unknownPool = CryptoDeck.createStandardDeck().filterNot { it in knownCards }
        var totalTricksSum = 0.0

        val startLeader = state.dealer.next()

        repeat(iterations) {
            val dealtHands = determinizeHands(
                mySeat = seat,
                myHand = hand,
                handSizes = Seat.entries.associateWith { state.cardsInHand },
                unknownPool = unknownPool,
                voidSuits = Seat.entries.associateWith { emptySet() },
                exposedCard = exposedDealerCard,
                exposedOwner = state.dealer,
                rng = rng
            )
            // Use actual bids already placed by earlier seats; estimate realistic bids for the rest
            val simTargetBids = Seat.entries.associateWith { s ->
                when {
                    s == seat -> state.cardsInHand // evaluate our own hand without artificially capping
                    state.bids.containsKey(s) -> state.bids[s]!!
                    else -> Math.round(estimateTricksMedium(dealtHands[s]!!, trump, state.cardsInHand)).toInt()
                        .coerceIn(0, state.cardsInHand)
                }
            }
            val wonBySeat = simulateRemainingHand(
                hands = dealtHands,
                currentTrick = emptyList(),
                nextLeader = startLeader,
                trump = trump,
                targetBids = simTargetBids
            )
            val myWon = wonBySeat[seat] ?: 0
            trickCounts[myWon.coerceIn(0, state.cardsInHand)]++
            totalTricksSum += myWon
        }

        // Mild histogram smoothing across adjacent counts reduces finite-sample MC noise on larger hands
        val smoothedProbs = DoubleArray(state.cardsInHand + 1)
        val totalIter = iterations.toDouble()
        for (t in 0..state.cardsInHand) {
            val raw = trickCounts[t].toDouble() / totalIter
            if (state.cardsInHand >= 4) {
                val left = if (t > 0) trickCounts[t - 1].toDouble() / totalIter else 0.0
                val right = if (t < state.cardsInHand) trickCounts[t + 1].toDouble() / totalIter else 0.0
                smoothedProbs[t] = 0.72 * raw + 0.14 * left + 0.14 * right
            } else {
                smoothedProbs[t] = raw
            }
        }

        val evMap = LinkedHashMap<Int, Double>()
        for (bid in allowedBids) {
            var ev = 0.0
            for (t in 0..state.cardsInHand) {
                ev += smoothedProbs[t] * GameRules.scoreForHand(bid, t)
            }
            evMap[bid] = ev
        }
        val bestBid = evMap.maxByOrNull { it.value }?.key ?: allowedBids.first()
        return MonteCarloBidEstimate(
            expectedTricks = totalTricksSum / totalIter,
            chosenBid = bestBid,
            iterations = iterations,
            bidEvMap = evMap
        )
    }

    private fun monteCarloPlay(
        state: GameUiState,
        seat: Seat,
        hand: List<Card>,
        legalMoves: List<Card>,
        iterations: Int
    ): Pair<Card, List<MonteCarloPlayEstimate>> {
        val rng = Random(CryptoDeck.nextInt(Int.MAX_VALUE))
        val trump = state.trumpSuit

        // Exclude my hand, current trick cards, and previously played cards
        val knownCards = HashSet<Card>(hand)
        state.playedCardsHistory.forEach { knownCards.add(it) }
        state.currentTrick.forEach { knownCards.add(it.card) }

        val exposedOwner = state.dealer
        val exposedDealerCard = if (state.mode == GameMode.CLASSIC_1930 &&
            exposedOwner != seat &&
            state.trumpCard != null &&
            !knownCards.contains(state.trumpCard)
        ) state.trumpCard else null
        if (exposedDealerCard != null) knownCards.add(exposedDealerCard)

        val unknownPool = CryptoDeck.createStandardDeck().filterNot { it in knownCards }
        val handSizes = Seat.entries.associateWith { s -> state.hands[s]?.size ?: 0 }

        // Pre-sample determinizations once for variance reduction across candidate moves (CRN)
        val samples = ArrayList<Map<Seat, MutableList<Card>>>(iterations)
        repeat(iterations) {
            samples.add(
                determinizeHands(
                    mySeat = seat,
                    myHand = hand,
                    handSizes = handSizes,
                    unknownPool = unknownPool,
                    voidSuits = state.voidSuits,
                    exposedCard = exposedDealerCard,
                    exposedOwner = exposedOwner,
                    rng = rng
                )
            )
        }

        val myBid = state.bids[seat] ?: 0
        val myAlreadyWon = state.tricksWon[seat] ?: 0
        val targetBids = Seat.entries.associateWith { s ->
            (state.bids[s] ?: 0) - (state.tricksWon[s] ?: 0)
        }

        val estimates = ArrayList<MonteCarloPlayEstimate>(legalMoves.size)
        for (move in legalMoves) {
            var scoreSum = 0.0
            var tricksLeftSum = 0.0
            for (sample in samples) {
                val simHands = Seat.entries.associateWith { s -> sample[s]!!.toMutableList() }
                simHands[seat]!!.remove(move)
                val simTrick = state.currentTrick.toMutableList()
                simTrick.add(PlayedCard(seat, move))

                val simTricks = simulateRemainingHand(
                    hands = simHands,
                    currentTrick = simTrick,
                    nextLeader = state.trickLeader,
                    trump = trump,
                    targetBids = targetBids
                )
                val extraWon = simTricks[seat] ?: 0
                val finalWon = myAlreadyWon + extraWon
                scoreSum += GameRules.scoreForHand(myBid, finalWon)
                tricksLeftSum += extraWon
            }
            estimates.add(
                MonteCarloPlayEstimate(
                    cardId = move.id,
                    expectedScore = scoreSum / iterations.toDouble(),
                    avgTricksLeft = tricksLeftSum / iterations.toDouble()
                )
            )
        }

        val myNeeded = myBid - myAlreadyWon
        val moveById = legalMoves.associateBy { it.id }
        estimates.sortWith(
            compareByDescending<MonteCarloPlayEstimate> { it.expectedScore }
                .thenByDescending { est ->
                    val c = moveById[est.cardId]
                    if (c == null) 0 else if (myNeeded == 0) c.rank.value else -c.rank.value
                }
        )
        val chosenId = estimates.first().cardId
        val chosenCard = moveById[chosenId] ?: legalMoves.first()
        return chosenCard to estimates
    }

    private fun determinizeHands(
        mySeat: Seat,
        myHand: List<Card>,
        handSizes: Map<Seat, Int>,
        unknownPool: List<Card>,
        voidSuits: Map<Seat, Set<Suit>>,
        exposedCard: Card?,
        exposedOwner: Seat,
        rng: Random
    ): Map<Seat, MutableList<Card>> {
        val result = Seat.entries.associateWith { mutableListOf<Card>() }
        result[mySeat]!!.addAll(myHand)

        val remainingNeeded = Seat.entries.associateWith { s ->
            if (s == mySeat) 0 else (handSizes[s] ?: 0)
        }.toMutableMap()

        if (exposedCard != null && exposedOwner != mySeat && (remainingNeeded[exposedOwner] ?: 0) > 0) {
            result[exposedOwner]!!.add(exposedCard)
            remainingNeeded[exposedOwner] = remainingNeeded[exposedOwner]!! - 1
        }

        val deck = unknownPool.toMutableList()
        deck.shuffle(rng)

        val others = Seat.entries.filter { it != mySeat }
        // First pass: assign randomly among valid non-void seats to avoid seat-order bias
        val leftovers = mutableListOf<Card>()
        for (card in deck) {
            val validSeats = others.filter { s ->
                (remainingNeeded[s] ?: 0) > 0 && card.suit !in (voidSuits[s] ?: emptySet())
            }
            if (validSeats.isNotEmpty()) {
                val target = validSeats[rng.nextInt(validSeats.size)]
                result[target]!!.add(card)
                remainingNeeded[target] = remainingNeeded[target]!! - 1
            } else {
                leftovers.add(card)
            }
        }
        // Fallback fill randomly among open seats for any constrained leftovers
        for (card in leftovers) {
            val openSeats = others.filter { (remainingNeeded[it] ?: 0) > 0 }
            if (openSeats.isEmpty()) break
            val openSeat = openSeats[rng.nextInt(openSeats.size)]
            result[openSeat]!!.add(card)
            remainingNeeded[openSeat] = remainingNeeded[openSeat]!! - 1
        }
        return result
    }

    private fun simulateRemainingHand(
        hands: Map<Seat, MutableList<Card>>,
        currentTrick: List<PlayedCard>,
        nextLeader: Seat,
        trump: Suit,
        targetBids: Map<Seat, Int>?
    ): Map<Seat, Int> {
        val tricksWon = IntArray(4)
        var leader = nextLeader
        val activeTrick = currentTrick.toMutableList()

        // Complete the in-progress trick first if any
        if (activeTrick.isNotEmpty()) {
            var turnSeat = activeTrick.last().seat.next()
            while (activeTrick.size < 4) {
                val hand = hands[turnSeat]!!
                if (hand.isEmpty()) break
                val card = fastRolloutPlay(
                    hand = hand,
                    trick = activeTrick,
                    trump = trump,
                    needed = targetBids?.get(turnSeat)?.minus(tricksWon[turnSeat.index])
                )
                hand.remove(card)
                activeTrick.add(PlayedCard(turnSeat, card))
                turnSeat = turnSeat.next()
            }
            if (activeTrick.size == 4) {
                val winner = GameRules.trickWinner(activeTrick, trump).seat
                tricksWon[winner.index]++
                leader = winner
                activeTrick.clear()
            }
        }

        // Play all remaining full tricks
        while (hands[leader]?.isNotEmpty() == true) {
            var turnSeat = leader
            for (i in 0 until 4) {
                val hand = hands[turnSeat]!!
                if (hand.isEmpty()) break
                val card = fastRolloutPlay(
                    hand = hand,
                    trick = activeTrick,
                    trump = trump,
                    needed = targetBids?.get(turnSeat)?.minus(tricksWon[turnSeat.index])
                )
                hand.remove(card)
                activeTrick.add(PlayedCard(turnSeat, card))
                turnSeat = turnSeat.next()
            }
            if (activeTrick.size == 4) {
                val winner = GameRules.trickWinner(activeTrick, trump).seat
                tricksWon[winner.index]++
                leader = winner
            }
            activeTrick.clear()
        }

        return Seat.entries.associateWith { tricksWon[it.index] }
    }

    private fun fastRolloutPlay(
        hand: List<Card>,
        trick: List<PlayedCard>,
        trump: Suit,
        needed: Int?
    ): Card {
        val legal = GameRules.legalMoves(hand, trick)
        if (legal.size == 1) return legal.first()
        // If needed > 0 we need tricks; if needed < 0 we already busted so extra tricks still earn +1 pt!
        val wantToWin = needed == null || needed != 0

        if (trick.isEmpty()) {
            if (!wantToWin) {
                val nonTrump = legal.filter { it.suit != trump }
                return (nonTrump.ifEmpty { legal }).minBy { it.rank.value }
            }
            // Prefer cashing side Aces first instead of blindly burning top trumps immediately
            val sideAces = legal.filter { it.suit != trump && it.rank == Rank.ACE }
            if (sideAces.isNotEmpty()) return sideAces.first()
            return if (needed != null && needed >= hand.size - 1) {
                legal.maxBy { cardStrength(it, trump, it.suit) }
            } else {
                val nonTrump = legal.filter { it.suit != trump }
                (nonTrump.ifEmpty { legal }).maxBy { it.rank.value }
            }
        }

        val ledSuit = trick.first().card.suit
        val bestSoFar = GameRules.trickWinner(trick, trump).card
        val winning = legal.filter { GameRules.beats(it, bestSoFar, ledSuit, trump) }
        val losing = legal.filterNot { GameRules.beats(it, bestSoFar, ledSuit, trump) }

        return if (wantToWin) {
            if (winning.isNotEmpty()) {
                if (trick.size == 3) {
                    winning.minBy { cardStrength(it, trump, ledSuit) }
                } else {
                    val nonTrumpWins = winning.filter { it.suit != trump }
                    if (nonTrumpWins.isNotEmpty()) nonTrumpWins.maxBy { it.rank.value }
                    else winning.minBy { it.rank.value }
                }
            } else {
                val nonTrump = legal.filter { it.suit != trump }
                (nonTrump.ifEmpty { legal }).minBy { it.rank.value }
            }
        } else {
            if (losing.isNotEmpty()) {
                val nonTrump = losing.filter { it.suit != trump }
                (nonTrump.ifEmpty { losing }).maxBy { it.rank.value }
            } else {
                winning.minBy { cardStrength(it, trump, ledSuit) }
            }
        }
    }

    private fun cardStrength(card: Card, trump: Suit, ledSuit: Suit?): Int {
        return when {
            card.suit == trump -> 100 + card.rank.value
            ledSuit != null && card.suit == ledSuit -> 40 + card.rank.value
            else -> card.rank.value
        }
    }
}

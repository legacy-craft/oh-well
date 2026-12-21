package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ClubAudioEngine
import com.example.data.StatsRepository
import com.example.game.BotAI
import com.example.game.BotDiagnosticInfo
import com.example.game.BotDifficulty
import com.example.game.Card
import com.example.game.CryptoDeck
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameRules
import com.example.game.GameSpeed
import com.example.game.GameUiState
import com.example.game.HandRecord
import com.example.game.ModeDifficultyStats
import com.example.game.PlayedCard
import com.example.game.Seat
import com.example.game.SeatHandScore
import com.example.game.StatsData
import com.example.game.Suit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StatsRepository(application)
    private val audio = ClubAudioEngine()

    private val _uiState = MutableStateFlow(
        GameUiState(
            mode = repository.loadMode(),
            difficulty = repository.loadDifficulty(),
            gameSpeed = repository.loadSpeed(),
            isMuted = repository.loadMuted(),
            stats = repository.loadStats()
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var activeBotJob: Job? = null
    private var trumpTapTimestamps = ArrayDeque<Long>()
    private var pendingShuffledDeck: List<Card> = emptyList()
    private var pendingCutDeck: List<Card> = emptyList()
    private var pendingCutSummary: String = ""

    init {
        audio.isMuted = _uiState.value.isMuted
    }

    fun onFirstUserGesture() {
        audio.unlock()
    }

    fun selectMode(mode: GameMode) {
        audio.unlock()
        repository.saveMode(mode)
        _uiState.update { it.copy(mode = mode) }
    }

    fun selectDifficulty(difficulty: BotDifficulty) {
        audio.unlock()
        repository.saveDifficulty(difficulty)
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun selectSpeed(speed: GameSpeed) {
        audio.unlock()
        repository.saveSpeed(speed)
        _uiState.update { it.copy(gameSpeed = speed) }
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        audio.isMuted = next
        repository.saveMuted(next)
        _uiState.update { it.copy(isMuted = next) }
    }

    fun setScorepadVisible(visible: Boolean) {
        audio.unlock()
        _uiState.update { it.copy(showScorepad = visible) }
    }

    fun setStatsVisible(visible: Boolean) {
        audio.unlock()
        _uiState.update { it.copy(showStats = visible) }
    }

    fun resetStatistics() {
        val fresh = repository.resetStats()
        _uiState.update { it.copy(stats = fresh) }
    }

    fun requestReturnMenu() {
        val state = _uiState.value
        if (state.phase == GamePhase.GAME_OVER || state.phase == GamePhase.MENU) {
            returnToMenu()
        } else {
            _uiState.update { it.copy(showExitConfirm = true) }
        }
    }

    fun cancelExitConfirm() {
        _uiState.update { it.copy(showExitConfirm = false) }
    }

    fun returnToMenu() {
        activeBotJob?.cancel()
        _uiState.update {
            it.copy(
                phase = GamePhase.MENU,
                showScorepad = false,
                showExitConfirm = false,
                diagnosticMode = false,
                showDiagnosticDialog = false,
                hands = emptyMap(),
                trumpCard = null,
                dealingTargetSeat = null,
                dealingStepIndex = 0,
                dealingDealtCounts = emptyMap(),
                ohWellFlashes = emptySet(),
                sadTromboneSeats = emptySet()
            )
        }
    }

    override fun onCleared() {
        activeBotJob?.cancel()
        audio.release()
        super.onCleared()
    }

    /**
     * Easter Egg: 5 rapid taps on the trump indicator enables Audit Mode and opens the
     * opaque diagnostic dialog. While active, a single tap re-opens the dialog cleanly.
     */
    fun onTrumpIndicatorTapped() {
        audio.unlock()
        if (_uiState.value.diagnosticMode) {
            _uiState.update { it.copy(showDiagnosticDialog = true) }
            return
        }
        val now = System.currentTimeMillis()
        trumpTapTimestamps.addLast(now)
        while (trumpTapTimestamps.isNotEmpty() && now - trumpTapTimestamps.first() > 2200L) {
            trumpTapTimestamps.removeFirst()
        }
        if (trumpTapTimestamps.size >= 5) {
            trumpTapTimestamps.clear()
            _uiState.update { state ->
                state.copy(
                    diagnosticMode = true,
                    showDiagnosticDialog = true,
                    statusMessage = "Audit mode ON · CSPRNG verified"
                )
            }
        }
    }

    fun setDiagnosticDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showDiagnosticDialog = visible) }
    }

    fun turnOffAuditMode() {
        _uiState.update {
            it.copy(
                diagnosticMode = false,
                showDiagnosticDialog = false,
                statusMessage = "Audit mode OFF"
            )
        }
    }

    fun startNewMatch() {
        audio.unlock()
        activeBotJob?.cancel()
        val mode = _uiState.value.mode
        val difficulty = _uiState.value.difficulty
        // Random starting dealer via SecureRandom
        val initialDealer = Seat.fromIndex(CryptoDeck.nextInt(4))
        // Shuffle bot difficulty assignments fresh on every match in Mixed mode
        val assignedSeatDifficulties = assignBotDifficulties(difficulty)
        _uiState.update {
            it.copy(
                mode = mode,
                difficulty = difficulty,
                seatDifficulties = assignedSeatDifficulties,
                handNumber = 1,
                isTieBreaker = false,
                dealer = initialDealer,
                totalScores = Seat.entries.associateWith { 0 },
                handHistory = emptyList(),
                winners = emptyList(),
                showScorepad = false,
                showStats = false,
                lastHandSummaryRecord = null,
                ohWellFlashes = emptySet(),
                sadTromboneSeats = emptySet()
            )
        }
        prepareHandForCut(handNumber = 1, dealer = initialDealer, isTieBreaker = false)
    }

    private fun assignBotDifficulties(selected: BotDifficulty): Map<Seat, BotDifficulty> {
        val botSeats = listOf(Seat.WEST, Seat.NORTH, Seat.EAST)
        if (selected != BotDifficulty.MIXED) {
            return botSeats.associateWith { selected }
        }
        val pool = mutableListOf(BotDifficulty.EASY, BotDifficulty.MEDIUM, BotDifficulty.HARD)
        // Unbiased Fisher-Yates powered by SecureRandom so no fixed seat-to-level mapping exists
        for (i in pool.lastIndex downTo 1) {
            val j = CryptoDeck.nextInt(i + 1)
            val tmp = pool[i]
            pool[i] = pool[j]
            pool[j] = tmp
        }
        return botSeats.mapIndexed { idx, seat -> seat to pool[idx] }.toMap()
    }

    fun startNextHand() {
        audio.unlock()
        activeBotJob?.cancel()
        val state = _uiState.value
        val nextDealer = state.dealer.next()
        val (_, needsTieBreaker) = GameRules.isGameOver(
            mode = state.mode,
            handNumber = state.handNumber,
            isTieBreaker = state.isTieBreaker,
            totalScores = state.totalScores
        )
        val nextHandNumber = state.handNumber + 1
        prepareHandForCut(handNumber = nextHandNumber, dealer = nextDealer, isTieBreaker = needsTieBreaker)
    }

    private fun prepareHandForCut(handNumber: Int, dealer: Seat, isTieBreaker: Boolean) {
        val state = _uiState.value
        val cardsEach = GameRules.cardsForHand(state.mode, handNumber, isTieBreaker)
        val shuffled = CryptoDeck.shuffleFisherYates()
        pendingShuffledDeck = shuffled
        // Player seated to the dealer's right cuts the deck (previous in clockwise order)
        val cutter = dealer.previous()
        val suggestedCut = if (cutter.isHuman) 26 else (12 + CryptoDeck.nextInt(29))

        _uiState.update {
            it.copy(
                phase = GamePhase.CUTTING,
                handNumber = handNumber,
                cardsInHand = cardsEach,
                isTieBreaker = isTieBreaker,
                dealer = dealer,
                cutter = cutter,
                cutIndex = suggestedCut,
                isCutAnimating = false,
                currentTurn = cutter,
                hands = emptyMap(),
                bids = emptyMap(),
                tricksWon = Seat.entries.associateWith { 0 },
                currentTrick = emptyList(),
                lastTrickWinner = null,
                lastWinningCard = null,
                trumpCard = null,
                playedCardsHistory = emptyList(),
                voidSuits = Seat.entries.associateWith { emptySet() },
                ohWellFlashes = emptySet(),
                sadTromboneSeats = emptySet(),
                botDiagnostics = emptyMap(),
                dealingTargetSeat = null,
                dealingStepIndex = 0,
                dealingDealtCounts = emptyMap(),
                lastHandSummaryRecord = null,
                statusMessage = if (cutter.isHuman) {
                    "Cut the deck (right of ${dealer.fullName})"
                } else {
                    "${cutter.fullName} cuts the deck…"
                }
            )
        }

        if (!cutter.isHuman) {
            activeBotJob?.cancel()
            activeBotJob = viewModelScope.launch {
                delay(240L)
                val snap = _uiState.value
                if (snap.phase != GamePhase.CUTTING || snap.cutter.isHuman) return@launch
                executeCutAndDeal(suggestedCut, cutter)
            }
        }
    }

    fun performSouthCut(cutIndex: Int) {
        audio.unlock()
        val state = _uiState.value
        if (state.phase != GamePhase.CUTTING || !state.cutter.isHuman || state.isCutAnimating) return
        val clamped = cutIndex.coerceIn(8, 44)
        activeBotJob?.cancel()
        activeBotJob = viewModelScope.launch {
            executeCutAndDeal(clamped, Seat.SOUTH)
        }
    }

    private suspend fun executeCutAndDeal(cutIndex: Int, cutter: Seat) {
        val speed = _uiState.value.gameSpeed
        audio.playDeckCut()
        _uiState.update {
            it.copy(
                cutIndex = cutIndex,
                isCutAnimating = true,
                statusMessage = "${cutter.fullName} cuts at $cutIndex…"
            )
        }
        delay(speed.cutAnimMs)
        val snapshot = _uiState.value
        if (snapshot.phase != GamePhase.CUTTING) return

        val baseDeck = pendingShuffledDeck.ifEmpty { CryptoDeck.shuffleFisherYates() }
        val safeCut = cutIndex.coerceIn(1, baseDeck.lastIndex)
        // Genuine cyclic shift of the CSPRNG Fisher-Yates deck
        val cutDeck = baseDeck.drop(safeCut) + baseDeck.take(safeCut)
        val cutSummary = "Cut @$safeCut (${cutter.shortCode})"
        pendingCutDeck = cutDeck
        pendingCutSummary = cutSummary

        // Deal cards one by one clockwise around the table, sorting South's hand progressively by suit
        val cardsEach = GameRules.cardsForHand(snapshot.mode, snapshot.handNumber, snapshot.isTieBreaker)
        val totalToDeal = cardsEach * 4
        val dealt = Seat.entries.associateWith { mutableListOf<Card>() }
        val counts = Seat.entries.associateWith { 0 }.toMutableMap()
        _uiState.update {
            it.copy(
                phase = GamePhase.DEALING,
                isCutAnimating = false,
                lastCutSummary = cutSummary,
                hands = emptyMap(),
                trumpCard = null,
                dealingTargetSeat = null,
                dealingStepIndex = 0,
                dealingDealtCounts = counts.toMap(),
                statusMessage = "Dealing $cardsEach cards each…"
            )
        }

        var cursor = 0
        var seat = snapshot.dealer.next()
        while (cursor < totalToDeal) {
            while (_uiState.value.showExitConfirm && _uiState.value.phase == GamePhase.DEALING) {
                delay(100L)
            }
            if (_uiState.value.phase != GamePhase.DEALING) return
            val dealtCard = cutDeck[cursor++]
            dealt[seat]!!.add(dealtCard)
            counts[seat] = dealt[seat]!!.size
            val updatedSouthHand = if (seat == Seat.SOUTH) {
                GameRules.sortHand(dealt[Seat.SOUTH]!!)
            } else {
                null
            }

            audio.playDealTick()
            _uiState.update { cur ->
                cur.copy(
                    dealingTargetSeat = seat,
                    dealingStepIndex = cursor,
                    dealingDealtCounts = counts.toMap(),
                    hands = if (updatedSouthHand != null) {
                        cur.hands + (Seat.SOUTH to updatedSouthHand)
                    } else {
                        cur.hands
                    }
                )
            }
            delay(speed.dealStepMs)
            seat = seat.next()
        }
        while (_uiState.value.showExitConfirm && _uiState.value.phase == GamePhase.DEALING) {
            delay(100L)
        }
        delay(180L)
        if (_uiState.value.phase != GamePhase.DEALING) return

        dealCutDeck(
            deck = cutDeck,
            handNumber = snapshot.handNumber,
            dealer = snapshot.dealer,
            isTieBreaker = snapshot.isTieBreaker,
            cutSummary = cutSummary
        )
    }

    fun skipDealing() {
        val snapshot = _uiState.value
        if (snapshot.phase != GamePhase.DEALING) return
        activeBotJob?.cancel()
        val deck = pendingCutDeck.ifEmpty { CryptoDeck.shuffleFisherYates() }
        dealCutDeck(
            deck = deck,
            handNumber = snapshot.handNumber,
            dealer = snapshot.dealer,
            isTieBreaker = snapshot.isTieBreaker,
            cutSummary = pendingCutSummary
        )
    }

    private fun dealCutDeck(
        deck: List<Card>,
        handNumber: Int,
        dealer: Seat,
        isTieBreaker: Boolean,
        cutSummary: String
    ) {
        val state = _uiState.value
        val mode = state.mode
        val cardsEach = GameRules.cardsForHand(mode, handNumber, isTieBreaker)
        val fingerprint = CryptoDeck.auditFingerprint(deck)

        val dealt = mutableMapOf<Seat, MutableList<Card>>()
        Seat.entries.forEach { dealt[it] = mutableListOf() }

        var cursor = 0
        var seat = dealer.next()
        val totalToDeal = cardsEach * 4
        while (cursor < totalToDeal) {
            dealt[seat]!!.add(deck[cursor++])
            seat = seat.next()
        }

        val trumpCardRaw: Card
        val trumpSuit: Suit
        if (mode == GameMode.CLASSIC_1930) {
            // Last card dealt to the dealer is turned face-up and stays in dealer's hand!
            val dealerCards = dealt[dealer]!!
            val lastIdx = dealerCards.lastIndex
            val exposed = dealerCards[lastIdx].copy(isExposedTrump = true)
            dealerCards[lastIdx] = exposed
            trumpCardRaw = exposed
            trumpSuit = exposed.suit
        } else {
            // First card of the remaining talon determines trump suit
            trumpCardRaw = deck[cursor]
            trumpSuit = trumpCardRaw.suit
        }

        val sortedHands = Seat.entries.associateWith { s ->
            GameRules.sortHand(dealt[s]!!)
        }

        // Update trump distribution statistics right away when dealt
        val updatedTrumpDist = state.stats.trumpDistribution.toMutableMap()
        updatedTrumpDist[trumpSuit] = (updatedTrumpDist[trumpSuit] ?: 0) + 1
        val newStats = state.stats.copy(trumpDistribution = updatedTrumpDist)
        repository.saveStats(newStats)

        val firstBidder = dealer.next()
        val message = if (isTieBreaker) {
            "Tie-breaker hand · ${trumpSuit.displayName} ${trumpSuit.symbol} trump"
        } else {
            "Hand $handNumber · ${firstBidder.fullName} bids first"
        }

        _uiState.update {
            it.copy(
                phase = GamePhase.BIDDING,
                handNumber = handNumber,
                cardsInHand = cardsEach,
                isTieBreaker = isTieBreaker,
                dealer = dealer,
                isCutAnimating = false,
                lastCutSummary = cutSummary,
                currentTurn = firstBidder,
                trickLeader = firstBidder,
                trumpSuit = trumpSuit,
                trumpCard = trumpCardRaw,
                hands = sortedHands,
                bids = emptyMap(),
                tricksWon = Seat.entries.associateWith { 0 },
                currentTrick = emptyList(),
                lastTrickWinner = null,
                lastWinningCard = null,
                playedCardsHistory = emptyList(),
                voidSuits = Seat.entries.associateWith { emptySet() },
                ohWellFlashes = emptySet(),
                sadTromboneSeats = emptySet(),
                botDiagnostics = emptyMap(),
                dealingTargetSeat = null,
                dealingStepIndex = 0,
                dealingDealtCounts = emptyMap(),
                deckAuditFingerprint = fingerprint,
                stats = newStats,
                lastHandSummaryRecord = null,
                statusMessage = message
            )
        }

        if (!firstBidder.isHuman) {
            scheduleBotBid(firstBidder)
        }
    }

    fun submitSouthBid(bid: Int) {
        audio.unlock()
        val state = _uiState.value
        if (state.phase != GamePhase.BIDDING || state.currentTurn != Seat.SOUTH) return
        if (bid !in 0..state.cardsInHand) return
        if (state.forbiddenBidForCurrentSeat == bid) return
        recordBid(Seat.SOUTH, bid, null)
    }

    private fun scheduleBotBid(seat: Seat) {
        activeBotJob?.cancel()
        activeBotJob = viewModelScope.launch {
            delay(_uiState.value.gameSpeed.botBidMs)
            val snapshot = _uiState.value
            if (snapshot.phase != GamePhase.BIDDING || snapshot.currentTurn != seat) return@launch
            val hand = snapshot.hands[seat] ?: return@launch
            val forbidden = snapshot.forbiddenBidForCurrentSeat
            val (bid, diagnostic) = withContext(Dispatchers.Default) {
                BotAI.chooseBid(snapshot, seat, hand, forbidden)
            }
            recordBid(seat, bid, diagnostic)
        }
    }

    private fun recordBid(seat: Seat, bid: Int, diagnostic: BotDiagnosticInfo?) {
        val state = _uiState.value
        val newBids = state.bids + (seat to bid)
        val newDiag = if (diagnostic != null) state.botDiagnostics + (seat to diagnostic) else state.botDiagnostics

        audio.playCardLay(isTrump = false)

        if (newBids.size == 4) {
            val leader = state.dealer.next()
            _uiState.update {
                it.copy(
                    bids = newBids,
                    botDiagnostics = newDiag,
                    phase = GamePhase.PLAYING,
                    currentTurn = leader,
                    trickLeader = leader,
                    statusMessage = if (leader.isHuman) "Your lead" else "${leader.fullName} leads"
                )
            }
            if (!leader.isHuman) {
                scheduleBotPlay(leader)
            }
        } else {
            val nextSeat = seat.next()
            _uiState.update {
                it.copy(
                    bids = newBids,
                    botDiagnostics = newDiag,
                    currentTurn = nextSeat,
                    statusMessage = if (nextSeat.isHuman) "Your turn to bid" else "${nextSeat.fullName} is bidding…"
                )
            }
            if (!nextSeat.isHuman) {
                scheduleBotBid(nextSeat)
            }
        }
    }

    fun playSouthCard(card: Card) {
        audio.unlock()
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.currentTurn != Seat.SOUTH) return
        val legal = state.southPlayableCards
        if (card !in legal) return
        executeCardPlay(Seat.SOUTH, card, null)
    }

    private fun scheduleBotPlay(seat: Seat) {
        activeBotJob?.cancel()
        activeBotJob = viewModelScope.launch {
            delay(_uiState.value.gameSpeed.botPlayMs)
            val snapshot = _uiState.value
            if (snapshot.phase != GamePhase.PLAYING || snapshot.currentTurn != seat) return@launch
            val hand = snapshot.hands[seat] ?: return@launch
            val (card, diagnostic) = withContext(Dispatchers.Default) {
                BotAI.chooseCard(snapshot, seat, hand)
            }
            executeCardPlay(seat, card, diagnostic)
        }
    }

    private fun executeCardPlay(seat: Seat, card: Card, diagnostic: BotDiagnosticInfo?) {
        val state = _uiState.value
        val hand = state.hands[seat] ?: return
        val remaining = hand.filterNot { it == card }
        val newHands = state.hands + (seat to remaining)
        val newTrick = state.currentTrick + PlayedCard(seat, card)
        val newPlayedHistory = state.playedCardsHistory + card

        // Record observed void suit if player could not follow the led suit
        val newVoids = state.voidSuits.toMutableMap()
        val ledSuit = state.currentTrick.firstOrNull()?.card?.suit
        if (ledSuit != null && card.suit != ledSuit) {
            newVoids[seat] = (newVoids[seat] ?: emptySet()) + ledSuit
        }

        // If the dealer's exposed trump card is now played, clear it from visual exposed badge
        val remainingTrumpCard = if (state.mode == GameMode.CLASSIC_1930 && state.trumpCard == card) {
            state.trumpCard.copy(isExposedTrump = false)
        } else {
            state.trumpCard
        }

        val newDiag = if (diagnostic != null) state.botDiagnostics + (seat to diagnostic) else state.botDiagnostics

        // Synthesized felt placement audio (richer body for trumps)
        audio.playCardLay(isTrump = card.suit == state.trumpSuit)

        if (newTrick.size == 4) {
            val winnerPlay = GameRules.trickWinner(newTrick, state.trumpSuit)
            _uiState.update {
                it.copy(
                    hands = newHands,
                    currentTrick = newTrick,
                    playedCardsHistory = newPlayedHistory,
                    voidSuits = newVoids,
                    trumpCard = remainingTrumpCard,
                    botDiagnostics = newDiag,
                    phase = GamePhase.TRICK_RESOLVING,
                    lastTrickWinner = winnerPlay.seat,
                    lastWinningCard = winnerPlay.card,
                    statusMessage = "${winnerPlay.seat.fullName} wins the trick (${winnerPlay.card.id})"
                )
            }
            resolveTrickAfterPause(winnerPlay.seat)
        } else {
            val nextSeat = seat.next()
            _uiState.update {
                it.copy(
                    hands = newHands,
                    currentTrick = newTrick,
                    playedCardsHistory = newPlayedHistory,
                    voidSuits = newVoids,
                    trumpCard = remainingTrumpCard,
                    botDiagnostics = newDiag,
                    currentTurn = nextSeat,
                    statusMessage = if (nextSeat.isHuman) "Your turn to play" else "${nextSeat.fullName}'s turn"
                )
            }
            if (!nextSeat.isHuman) {
                scheduleBotPlay(nextSeat)
            }
        }
    }

    private fun resolveTrickAfterPause(winner: Seat) {
        activeBotJob?.cancel()
        activeBotJob = viewModelScope.launch {
            delay(_uiState.value.gameSpeed.trickPauseMs)
            val state = _uiState.value
            if (state.phase != GamePhase.TRICK_RESOLVING) return@launch

            audio.playTrickSweep()

            val newWon = state.tricksWon.toMutableMap()
            newWon[winner] = (newWon[winner] ?: 0) + 1

            // Detect immediate Classic 1930 "Oh! Well…" bust when a player exceeds their bid?
            // Spec says missed bet at end of hand or bust — let's show discreet "Oh! Well…" flash on bust AND at end of hand!
            val winnerBid = state.bids[winner] ?: 0
            val winnerTricks = newWon[winner] ?: 0
            val instantOhWell = if (state.mode == GameMode.CLASSIC_1930 && winnerTricks > winnerBid) {
                state.ohWellFlashes + winner
            } else {
                state.ohWellFlashes
            }

            val handFinished = state.hands.values.all { it.isEmpty() }
            if (handFinished) {
                finishHand(newWon, instantOhWell)
            } else {
                _uiState.update {
                    it.copy(
                        tricksWon = newWon,
                        currentTrick = emptyList(),
                        lastTrickWinner = winner,
                        lastWinningCard = null,
                        ohWellFlashes = instantOhWell,
                        phase = GamePhase.PLAYING,
                        currentTurn = winner,
                        trickLeader = winner,
                        statusMessage = if (winner.isHuman) "Your lead" else "${winner.fullName} leads"
                    )
                }
                if (!winner.isHuman) {
                    scheduleBotPlay(winner)
                }
            }
        }
    }

    private fun finishHand(finalTricks: Map<Seat, Int>, existingFlashes: Set<Seat>) {
        val state = _uiState.value
        val newTotals = state.totalScores.toMutableMap()
        val seatScores = mutableMapOf<Seat, SeatHandScore>()
        val missedSeats = mutableSetOf<Seat>()
        val sadTromboneSeats = mutableSetOf<Seat>()

        for (seat in Seat.entries) {
            val bid = state.bids[seat] ?: 0
            val won = finalTricks[seat] ?: 0
            val pts = GameRules.scoreForHand(bid, won)
            val exact = won == bid
            val cum = (newTotals[seat] ?: 0) + pts
            newTotals[seat] = cum
            seatScores[seat] = SeatHandScore(bid, won, pts, cum, exact)
            if (!exact) {
                missedSeats.add(seat)
                if (bid == 0 && won == 1) {
                    sadTromboneSeats.add(seat)
                }
            }
        }

        // Audio cue for missed bids
        if (missedSeats.isNotEmpty()) {
            when (state.mode) {
                GameMode.CLASSIC_1930 -> audio.playClassicOhWellChord()
                GameMode.MODERN_UP_DOWN -> {
                    if (sadTromboneSeats.isNotEmpty()) {
                        audio.playSadTrombone()
                    } else {
                        audio.playModernMissedMotif()
                    }
                }
            }
        }

        // Update local statistics for South (human player)
        val southBid = state.bids[Seat.SOUTH] ?: 0
        val southWon = finalTricks[Seat.SOUTH] ?: 0
        val southExact = southWon == southBid
        val southFailedZeroOne = (southBid == 0 && southWon == 1)

        var updatedStats = state.stats.copy(
            totalHandsPlayed = state.stats.totalHandsPlayed + 1,
            totalExactBids = state.stats.totalExactBids + (if (southExact) 1 else 0),
            failedZeroOneTrick = state.stats.failedZeroOneTrick + (if (southFailedZeroOne) 1 else 0)
        )

        val record = HandRecord(
            handNumber = state.handNumber,
            cardsDealt = state.cardsInHand,
            dealer = state.dealer,
            trumpSuit = state.trumpSuit,
            trumpCardLabel = state.trumpCard?.id ?: state.trumpSuit.symbol,
            isTieBreaker = state.isTieBreaker,
            scores = seatScores
        )
        val newHistory = state.handHistory + record

        val (isGameOver, needsTieBreaker) = GameRules.isGameOver(
            mode = state.mode,
            handNumber = state.handNumber,
            isTieBreaker = state.isTieBreaker,
            totalScores = newTotals
        )

        val winners = if (isGameOver) GameRules.winnersFromScores(newTotals) else emptyList()
        if (isGameOver) {
            val southScore = newTotals[Seat.SOUTH] ?: 0
            val southWonMatch = Seat.SOUTH in winners
            val key = StatsData.bucketKey(state.mode, state.difficulty)
            val prevBucket = updatedStats.breakdown[key] ?: ModeDifficultyStats()
            val newBreakdown = updatedStats.breakdown.toMutableMap()
            newBreakdown[key] = ModeDifficultyStats(
                played = prevBucket.played + 1,
                won = prevBucket.won + (if (southWonMatch) 1 else 0)
            )
            updatedStats = updatedStats.copy(
                breakdown = newBreakdown,
                highScoreClassic = if (state.mode == GameMode.CLASSIC_1930) {
                    maxOf(updatedStats.highScoreClassic, southScore)
                } else updatedStats.highScoreClassic,
                highScoreModern = if (state.mode == GameMode.MODERN_UP_DOWN) {
                    maxOf(updatedStats.highScoreModern, southScore)
                } else updatedStats.highScoreModern
            )
        }
        repository.saveStats(updatedStats)

        val flashes = if (state.mode == GameMode.CLASSIC_1930) existingFlashes + missedSeats else emptySet()
        val statusMsg = when {
            isGameOver && Seat.SOUTH in winners -> "Victory! You win the match."
            isGameOver -> "${winners.joinToString(" & ") { it.fullName }} wins the match."
            needsTieBreaker -> "Scores tied! Tie-breaker hand required."
            else -> "Hand ${state.handNumber} complete"
        }

        _uiState.update {
            it.copy(
                tricksWon = finalTricks,
                totalScores = newTotals,
                currentTrick = emptyList(),
                lastWinningCard = null,
                handHistory = newHistory,
                lastHandSummaryRecord = record,
                ohWellFlashes = flashes,
                sadTromboneSeats = sadTromboneSeats,
                stats = updatedStats,
                winners = winners,
                phase = if (isGameOver) GamePhase.GAME_OVER else GamePhase.HAND_SUMMARY,
                statusMessage = statusMsg
            )
        }
    }
}

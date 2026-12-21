package com.example.game

import androidx.compose.runtime.Immutable

enum class Suit(
    val symbol: String,
    val displayName: String,
    val isRed: Boolean,
    val sortOrder: Int
) {
    SPADES("♠", "Spades", false, 0),
    HEARTS("♥", "Hearts", true, 1),
    CLUBS("♣", "Clubs", false, 2),
    DIAMONDS("♦", "Diamonds", true, 3)
}

enum class Rank(val value: Int, val label: String) {
    TWO(2, "2"),
    THREE(3, "3"),
    FOUR(4, "4"),
    FIVE(5, "5"),
    SIX(6, "6"),
    SEVEN(7, "7"),
    EIGHT(8, "8"),
    NINE(9, "9"),
    TEN(10, "10"),
    JACK(11, "J"),
    QUEEN(12, "Q"),
    KING(13, "K"),
    ACE(14, "A")
}

@Immutable
data class Card(
    val suit: Suit,
    val rank: Rank,
    val isExposedTrump: Boolean = false
) {
    val id: String get() = "${rank.label}${suit.symbol}"

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Card) return false
        return suit == other.suit && rank == other.rank
    }

    override fun hashCode(): Int = suit.hashCode() * 31 + rank.hashCode()
}

enum class Seat(val index: Int, val fullName: String, val shortCode: String, val isHuman: Boolean) {
    SOUTH(0, "South", "S", true),
    WEST(1, "West", "W", false),
    NORTH(2, "North", "N", false),
    EAST(3, "East", "E", false);

    fun next(): Seat = entries[(index + 1) % 4]
    fun previous(): Seat = entries[(index + 3) % 4]

    companion object {
        fun fromIndex(i: Int): Seat = entries[((i % 4) + 4) % 4]
    }
}

enum class GameMode(val title: String, val shortTitle: String, val subtitle: String) {
    CLASSIC_1930(
        title = "Oh! Well (1930)",
        shortTitle = "Classic 1930",
        subtitle = "13 cards each · Turn-up dealer trump · First to 100"
    ),
    MODERN_UP_DOWN(
        title = "Modern (Up & Down)",
        shortTitle = "Up & Down",
        subtitle = "19 hands (10 → 1 → 10) · Hook rule · Highest score wins"
    )
}

enum class BotDifficulty(val label: String, val shortDesc: String) {
    EASY("Easy", "Basic card & trump heuristic"),
    MEDIUM("Medium", "Tracks trumps & ducks safely"),
    HARD("Hard", "Monte Carlo (240 sims)"),
    MIXED("Mixed", "1 Easy, 1 Medium, 1 Hard (shuffled)")
}

enum class GameSpeed(
    val label: String,
    val botBidMs: Long,
    val botPlayMs: Long,
    val trickPauseMs: Long,
    val cutAnimMs: Long,
    val dealStepMs: Long
) {
    SLOW("Relaxed", botBidMs = 1250L, botPlayMs = 1400L, trickPauseMs = 2600L, cutAnimMs = 1350L, dealStepMs = 160L),
    NORMAL("Club", botBidMs = 880L, botPlayMs = 980L, trickPauseMs = 1900L, cutAnimMs = 950L, dealStepMs = 110L),
    FAST("Brisk", botBidMs = 560L, botPlayMs = 600L, trickPauseMs = 1250L, cutAnimMs = 650L, dealStepMs = 65L)
}

enum class GamePhase {
    MENU,
    CUTTING,
    DEALING,
    BIDDING,
    PLAYING,
    TRICK_RESOLVING,
    HAND_SUMMARY,
    GAME_OVER
}

@Immutable
data class PlayedCard(
    val seat: Seat,
    val card: Card
)

@Immutable
data class SeatHandScore(
    val bid: Int,
    val tricks: Int,
    val points: Int,
    val cumulative: Int,
    val exact: Boolean
)

@Immutable
data class HandRecord(
    val handNumber: Int,
    val cardsDealt: Int,
    val dealer: Seat,
    val trumpSuit: Suit,
    val trumpCardLabel: String,
    val isTieBreaker: Boolean = false,
    val scores: Map<Seat, SeatHandScore>
)

@Immutable
data class MonteCarloBidEstimate(
    val expectedTricks: Double,
    val chosenBid: Int,
    val iterations: Int,
    val bidEvMap: Map<Int, Double>
)

@Immutable
data class MonteCarloPlayEstimate(
    val cardId: String,
    val expectedScore: Double,
    val avgTricksLeft: Double
)

@Immutable
data class BotDiagnosticInfo(
    val seat: Seat,
    val bidEstimate: MonteCarloBidEstimate? = null,
    val playEstimates: List<MonteCarloPlayEstimate> = emptyList(),
    val lastActionNote: String = ""
)

@Immutable
data class ModeDifficultyStats(
    val played: Int = 0,
    val won: Int = 0
)

@Immutable
data class StatsData(
    val breakdown: Map<String, ModeDifficultyStats> = emptyMap(),
    val highScoreClassic: Int = 0,
    val highScoreModern: Int = 0,
    val totalHandsPlayed: Int = 0,
    val totalExactBids: Int = 0,
    val failedZeroOneTrick: Int = 0,
    val trumpDistribution: Map<Suit, Int> = Suit.entries.associateWith { 0 }
) {
    val bidAccuracyPercent: Int
        get() = if (totalHandsPlayed == 0) 0 else ((totalExactBids * 100.0) / totalHandsPlayed).toInt()

    fun getBucket(mode: GameMode, difficulty: BotDifficulty): ModeDifficultyStats =
        breakdown[bucketKey(mode, difficulty)] ?: ModeDifficultyStats()

    val totalGamesPlayed: Int get() = breakdown.values.sumOf { it.played }
    val totalGamesWon: Int get() = breakdown.values.sumOf { it.won }

    companion object {
        fun bucketKey(mode: GameMode, difficulty: BotDifficulty): String = "${mode.name}_${difficulty.name}"
    }
}

@Immutable
data class GameUiState(
    val phase: GamePhase = GamePhase.MENU,
    val mode: GameMode = GameMode.CLASSIC_1930,
    val difficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val isMuted: Boolean = false,
    val handNumber: Int = 1,
    val cardsInHand: Int = 13,
    val isTieBreaker: Boolean = false,
    val dealer: Seat = Seat.EAST,
    val cutter: Seat = Seat.NORTH,
    val cutIndex: Int = 26,
    val isCutAnimating: Boolean = false,
    val lastCutSummary: String = "",
    val currentTurn: Seat = Seat.SOUTH,
    val trickLeader: Seat = Seat.SOUTH,
    val trumpSuit: Suit = Suit.SPADES,
    val trumpCard: Card? = null,
    val hands: Map<Seat, List<Card>> = emptyMap(),
    val bids: Map<Seat, Int> = emptyMap(),
    val tricksWon: Map<Seat, Int> = emptyMap(),
    val totalScores: Map<Seat, Int> = Seat.entries.associateWith { 0 },
    val currentTrick: List<PlayedCard> = emptyList(),
    val lastTrickWinner: Seat? = null,
    val lastWinningCard: Card? = null,
    val playedCardsHistory: List<Card> = emptyList(),
    val voidSuits: Map<Seat, Set<Suit>> = Seat.entries.associateWith { emptySet() },
    val handHistory: List<HandRecord> = emptyList(),
    val ohWellFlashes: Set<Seat> = emptySet(),
    val sadTromboneSeats: Set<Seat> = emptySet(),
    val statusMessage: String = "",
    val winners: List<Seat> = emptyList(),
    val showScorepad: Boolean = false,
    val showStats: Boolean = false,
    val diagnosticMode: Boolean = false,
    val showDiagnosticDialog: Boolean = false,
    val deckAuditFingerprint: String = "",
    val botDiagnostics: Map<Seat, BotDiagnosticInfo> = emptyMap(),
    val stats: StatsData = StatsData(),
    val lastHandSummaryRecord: HandRecord? = null,
    val seatDifficulties: Map<Seat, BotDifficulty> = emptyMap(),
    val gameSpeed: GameSpeed = GameSpeed.NORMAL,
    val dealingTargetSeat: Seat? = null,
    val dealingStepIndex: Int = 0,
    val dealingDealtCounts: Map<Seat, Int> = emptyMap(),
    val showExitConfirm: Boolean = false
) {
    val dealingTotalDealt: Int get() = dealingDealtCounts.values.sum()
    val dealingTotalCards: Int get() = cardsInHand * 4

    fun difficultyForSeat(seat: Seat): BotDifficulty {
        val assigned = seatDifficulties[seat]
        if (assigned != null && assigned != BotDifficulty.MIXED) return assigned
        return if (difficulty == BotDifficulty.MIXED) BotDifficulty.MEDIUM else difficulty
    }

    val forbiddenBidForCurrentSeat: Int?
        get() {
            if (mode != GameMode.MODERN_UP_DOWN) return null
            if (phase != GamePhase.BIDDING) return null
            if (currentTurn != dealer) return null
            if (bids.size != 3) return null
            val sumSoFar = bids.values.sum()
            val forbidden = cardsInHand - sumSoFar
            return if (forbidden in 0..cardsInHand) forbidden else null
        }

    val southPlayableCards: Set<Card>
        get() {
            if (phase != GamePhase.PLAYING || currentTurn != Seat.SOUTH) return emptySet()
            val hand = hands[Seat.SOUTH] ?: return emptySet()
            return GameRules.legalMoves(hand, currentTrick).toSet()
        }
}

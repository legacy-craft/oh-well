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
import com.example.game.Rank
import com.example.game.Seat
import com.example.game.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OhWellRulesTest {

    @Test
    fun fisherYatesDeckHas52UniqueCards() {
        val shuffled = CryptoDeck.shuffleFisherYates()
        assertEquals(52, shuffled.size)
        assertEquals(52, shuffled.toSet().size)
    }

    @Test
    fun modernScheduleHas19HandsDownAndUp() {
        assertEquals(19, GameRules.MODERN_HAND_SCHEDULE.size)
        assertEquals(10, GameRules.MODERN_HAND_SCHEDULE.first())
        assertEquals(1, GameRules.MODERN_HAND_SCHEDULE[9])
        assertEquals(10, GameRules.MODERN_HAND_SCHEDULE.last())
    }

    @Test
    fun mustFollowSuitWhenAble() {
        val hand = listOf(
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.CLUBS, Rank.KING)
        )
        val trick = listOf(PlayedCard(Seat.NORTH, Card(Suit.HEARTS, Rank.TEN)))
        val legal = GameRules.legalMoves(hand, trick)
        assertEquals(listOf(Card(Suit.HEARTS, Rank.TWO)), legal)
    }

    @Test
    fun trumpBeatsLedSuit() {
        val trick = listOf(
            PlayedCard(Seat.NORTH, Card(Suit.HEARTS, Rank.ACE)),
            PlayedCard(Seat.EAST, Card(Suit.CLUBS, Rank.TWO)),
            PlayedCard(Seat.SOUTH, Card(Suit.HEARTS, Rank.KING)),
            PlayedCard(Seat.WEST, Card(Suit.SPADES, Rank.QUEEN))
        )
        val winner = GameRules.trickWinner(trick, Suit.CLUBS)
        assertEquals(Seat.EAST, winner.seat)
    }

    @Test
    fun hookRuleBlocksExactSumForDealerInModernMode() {
        val state = GameUiState(
            phase = GamePhase.BIDDING,
            mode = GameMode.MODERN_UP_DOWN,
            cardsInHand = 5,
            dealer = Seat.SOUTH,
            currentTurn = Seat.SOUTH,
            bids = mapOf(Seat.WEST to 2, Seat.NORTH to 1, Seat.EAST to 0)
        )
        assertEquals(2, state.forbiddenBidForCurrentSeat)
    }

    @Test
    fun classicTieBreakerWhenTopScoresEqualAbove100() {
        val tied = mapOf(
            Seat.SOUTH to 104,
            Seat.NORTH to 104,
            Seat.EAST to 88,
            Seat.WEST to 79
        )
        val (over, tieBreak) = GameRules.isGameOver(GameMode.CLASSIC_1930, 6, false, tied)
        assertFalse(over)
        assertTrue(tieBreak)
    }

    @Test
    fun monteCarloBotProducesValidBidWith240Iterations() {
        val deck = CryptoDeck.shuffleFisherYates()
        val hands = Seat.entries.associateWith { s ->
            GameRules.sortHand(deck.subList(s.index * 5, s.index * 5 + 5))
        }
        val state = GameUiState(
            phase = GamePhase.BIDDING,
            mode = GameMode.MODERN_UP_DOWN,
            difficulty = BotDifficulty.HARD,
            cardsInHand = 5,
            dealer = Seat.EAST,
            currentTurn = Seat.WEST,
            trumpSuit = Suit.SPADES,
            hands = hands
        )
        val (bid, diag) = BotAI.chooseBid(state, Seat.WEST, hands[Seat.WEST]!!, forbiddenBid = 2)
        assertTrue(bid in 0..5)
        assertTrue(bid != 2)
        assertEquals(240, diag.bidEstimate?.iterations)
    }

    @Test
    fun mixedDifficultyUsesPerSeatLevel() {
        val deck = CryptoDeck.shuffleFisherYates()
        val hands = Seat.entries.associateWith { s ->
            GameRules.sortHand(deck.subList(s.index * 5, s.index * 5 + 5))
        }
        val state = GameUiState(
            phase = GamePhase.BIDDING,
            mode = GameMode.CLASSIC_1930,
            difficulty = BotDifficulty.MIXED,
            seatDifficulties = mapOf(
                Seat.WEST to BotDifficulty.EASY,
                Seat.NORTH to BotDifficulty.MEDIUM,
                Seat.EAST to BotDifficulty.HARD
            ),
            cardsInHand = 5,
            dealer = Seat.EAST,
            currentTurn = Seat.WEST,
            trumpSuit = Suit.HEARTS,
            hands = hands
        )
        assertEquals(BotDifficulty.EASY, state.difficultyForSeat(Seat.WEST))
        assertEquals(BotDifficulty.MEDIUM, state.difficultyForSeat(Seat.NORTH))
        assertEquals(BotDifficulty.HARD, state.difficultyForSeat(Seat.EAST))
        val (_, diagHard) = BotAI.chooseBid(state, Seat.EAST, hands[Seat.EAST]!!, forbiddenBid = null)
        val (_, diagEasy) = BotAI.chooseBid(state, Seat.WEST, hands[Seat.WEST]!!, forbiddenBid = null)
        assertEquals(240, diagHard.bidEstimate?.iterations)
        assertEquals(null, diagEasy.bidEstimate)
    }
}

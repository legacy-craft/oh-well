package com.example

import com.example.game.Card
import com.example.game.CryptoDeck
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameRules
import com.example.game.GameSpeed
import com.example.game.GameUiState
import com.example.game.Seat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DealingFlowTest {

    @Test
    fun gameSpeedsAreStrictlyOrderedForDealing() {
        assertTrue(GameSpeed.SLOW.dealStepMs > GameSpeed.NORMAL.dealStepMs)
        assertTrue(GameSpeed.NORMAL.dealStepMs > GameSpeed.FAST.dealStepMs)
        assertTrue(GameSpeed.FAST.dealStepMs > 0L)
    }

    @Test
    fun dealingTotalsMatchCardsInHandTimesFour() {
        val classic = GameUiState(
            phase = GamePhase.DEALING,
            mode = GameMode.CLASSIC_1930,
            cardsInHand = 13,
            dealingDealtCounts = mapOf(
                Seat.SOUTH to 3,
                Seat.WEST to 3,
                Seat.NORTH to 4,
                Seat.EAST to 4
            )
        )
        assertEquals(14, classic.dealingTotalDealt)
        assertEquals(52, classic.dealingTotalCards)

        val modernOneCard = GameUiState(
            phase = GamePhase.DEALING,
            mode = GameMode.MODERN_UP_DOWN,
            cardsInHand = 1,
            dealingDealtCounts = mapOf(
                Seat.SOUTH to 1,
                Seat.WEST to 1,
                Seat.NORTH to 0,
                Seat.EAST to 0
            )
        )
        assertEquals(2, modernOneCard.dealingTotalDealt)
        assertEquals(4, modernOneCard.dealingTotalCards)
    }

    @Test
    fun progressiveClockwiseDealMatchesFullDealAndKeepsSouthSorted() {
        val deck = CryptoDeck.shuffleFisherYates()
        val dealer = Seat.WEST
        val cardsEach = 10
        val totalToDeal = cardsEach * 4

        val progressive = Seat.entries.associateWith { mutableListOf<Card>() }
        var seat = dealer.next()
        for (cursor in 0 until totalToDeal) {
            progressive[seat]!!.add(deck[cursor])
            if (seat == Seat.SOUTH) {
                val sortedNow = GameRules.sortHand(progressive[Seat.SOUTH]!!)
                val expectedOrder = sortedNow.sortedWith(
                    compareBy<Card> { it.suit.sortOrder }
                        .thenByDescending { it.rank.value }
                )
                assertEquals(expectedOrder, sortedNow)
            }
            seat = seat.next()
        }

        // Verify round-robin counts end evenly and cover all 40 unique cards
        Seat.entries.forEach { s ->
            assertEquals(cardsEach, progressive[s]!!.size)
        }
        val allDealt = progressive.values.flatten()
        assertEquals(totalToDeal, allDealt.size)
        assertEquals(totalToDeal, allDealt.toSet().size)
        // Talon card in Modern mode is deck[40], distinct from all dealt cards
        assertTrue(deck[totalToDeal] !in allDealt.toSet())
    }
}

package com.example.game

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Cryptographically fair 52-card deck shuffler using Fisher-Yates powered
 * exclusively by [SecureRandom] (anti-rigging CSPRNG equivalent of Web Crypto).
 */
object CryptoDeck {
    private val secureRandom = SecureRandom()

    fun createStandardDeck(): List<Card> {
        val deck = ArrayList<Card>(52)
        for (suit in Suit.entries) {
            for (rank in Rank.entries) {
                deck.add(Card(suit, rank))
            }
        }
        return deck
    }

    /**
     * Performs an unbiased Fisher-Yates shuffle using SecureRandom.
     * Uses rejection sampling via SecureRandom.nextInt(bound) to avoid modulo bias.
     */
    fun shuffleFisherYates(source: List<Card> = createStandardDeck()): List<Card> {
        val list = source.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
        return list
    }

    /**
     * Produces a short SHA-256 fingerprint of the dealt order for the
     * diagnostic transparency overlay (5 rapid taps on the trump badge).
     */
    fun auditFingerprint(shuffled: List<Card>): String {
        val raw = shuffled.joinToString(",") { it.id }
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.take(6).joinToString("") { "%02X".format(it) }
    }

    fun nextInt(bound: Int): Int = secureRandom.nextInt(bound)
}

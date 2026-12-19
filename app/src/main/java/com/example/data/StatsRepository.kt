package com.example.data

import android.content.Context
import com.example.game.BotDifficulty
import com.example.game.GameMode
import com.example.game.GameSpeed
import com.example.game.ModeDifficultyStats
import com.example.game.StatsData
import com.example.game.Suit
import org.json.JSONObject

/**
 * Persists audio preferences, selected mode/difficulty/speed, and offline match statistics
 * locally via SharedPreferences + JSON (100% offline, zero extra dependencies).
 */
class StatsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadMuted(): Boolean = prefs.getBoolean(KEY_MUTED, false)

    fun saveMuted(muted: Boolean) {
        prefs.edit().putBoolean(KEY_MUTED, muted).apply()
    }

    fun loadMode(): GameMode {
        val raw = prefs.getString(KEY_MODE, GameMode.CLASSIC_1930.name)
        return runCatching { GameMode.valueOf(raw ?: "") }.getOrDefault(GameMode.CLASSIC_1930)
    }

    fun saveMode(mode: GameMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }

    fun loadDifficulty(): BotDifficulty {
        val raw = prefs.getString(KEY_DIFFICULTY, BotDifficulty.MEDIUM.name)
        return runCatching { BotDifficulty.valueOf(raw ?: "") }.getOrDefault(BotDifficulty.MEDIUM)
    }

    fun saveDifficulty(difficulty: BotDifficulty) {
        prefs.edit().putString(KEY_DIFFICULTY, difficulty.name).apply()
    }

    fun loadSpeed(): GameSpeed {
        val raw = prefs.getString(KEY_SPEED, GameSpeed.NORMAL.name)
        return runCatching { GameSpeed.valueOf(raw ?: "") }.getOrDefault(GameSpeed.NORMAL)
    }

    fun saveSpeed(speed: GameSpeed) {
        prefs.edit().putString(KEY_SPEED, speed.name).apply()
    }

    fun loadStats(): StatsData {
        val raw = prefs.getString(KEY_STATS_JSON, null) ?: return StatsData()
        return runCatching {
            val json = JSONObject(raw)
            val breakdownMap = mutableMapOf<String, ModeDifficultyStats>()
            val bdObj = json.optJSONObject("breakdown")
            if (bdObj != null) {
                for (key in bdObj.keys()) {
                    val entry = bdObj.optJSONObject(key) ?: continue
                    breakdownMap[key] = ModeDifficultyStats(
                        played = entry.optInt("played", 0),
                        won = entry.optInt("won", 0)
                    )
                }
            }
            val trumpMap = mutableMapOf<Suit, Int>()
            val trObj = json.optJSONObject("trumpDistribution")
            for (suit in Suit.entries) {
                trumpMap[suit] = trObj?.optInt(suit.name, 0) ?: 0
            }
            StatsData(
                breakdown = breakdownMap,
                highScoreClassic = json.optInt("highScoreClassic", 0),
                highScoreModern = json.optInt("highScoreModern", 0),
                totalHandsPlayed = json.optInt("totalHandsPlayed", 0),
                totalExactBids = json.optInt("totalExactBids", 0),
                failedZeroOneTrick = json.optInt("failedZeroOneTrick", 0),
                trumpDistribution = trumpMap
            )
        }.getOrDefault(StatsData())
    }

    fun saveStats(stats: StatsData) {
        val bdObj = JSONObject()
        for ((k, v) in stats.breakdown) {
            bdObj.put(k, JSONObject().put("played", v.played).put("won", v.won))
        }
        val trObj = JSONObject()
        for (suit in Suit.entries) {
            trObj.put(suit.name, stats.trumpDistribution[suit] ?: 0)
        }
        val root = JSONObject()
            .put("breakdown", bdObj)
            .put("highScoreClassic", stats.highScoreClassic)
            .put("highScoreModern", stats.highScoreModern)
            .put("totalHandsPlayed", stats.totalHandsPlayed)
            .put("totalExactBids", stats.totalExactBids)
            .put("failedZeroOneTrick", stats.failedZeroOneTrick)
            .put("trumpDistribution", trObj)
        prefs.edit().putString(KEY_STATS_JSON, root.toString()).apply()
    }

    fun resetStats(): StatsData {
        val empty = StatsData()
        saveStats(empty)
        return empty
    }

    companion object {
        private const val PREFS_NAME = "oh_well_club_prefs"
        private const val KEY_MUTED = "muted"
        private const val KEY_MODE = "mode"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_SPEED = "game_speed"
        private const val KEY_STATS_JSON = "stats_json"
    }
}

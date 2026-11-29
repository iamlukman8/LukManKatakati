package com.lukman.katakati.game.stats

import kotlinx.serialization.Serializable

/** One player's line in a finished game. */
@Serializable
data class RecordPlayer(
    val name: String,
    val isComputer: Boolean,
    val finalScore: Int,
    val roundScores: List<Int>,
)

/** A finished game as stored in history. */
data class GameRecord(
    val gameId: Long,
    val startedAt: Long,
    val finishedAt: Long,
    val players: List<RecordPlayer>,
    val winnerIndex: Int,
) {
    val roundsPlayed: Int get() = players.firstOrNull()?.roundScores?.size ?: 0
    val winner: RecordPlayer? get() = players.getOrNull(winnerIndex)
}

data class PlayerStats(
    val name: String,
    val isComputer: Boolean,
    val gamesPlayed: Int,
    val wins: Int,
    val losses: Int,
    val totalPoints: Int,
    val roundsPlayed: Int,
    val bestRoundScore: Int,
    val bestFinalScore: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val lastPlayedAt: Long,
) {
    /** Win percentage, 0–100. */
    val winRate: Int get() = if (gamesPlayed == 0) 0 else (wins * 100 + gamesPlayed / 2) / gamesPlayed
    val averagePointsPerRound: Int get() = if (roundsPlayed == 0) 0 else (totalPoints + roundsPlayed / 2) / roundsPlayed
}

data class OverallStats(
    val gamesPlayed: Int,
    val roundsPlayed: Int,
    val bestRoundScore: Int,
    val bestRoundPlayer: String?,
)

object StatsCalculator {
    /** Per-player statistics, best players first (wins, then win rate, then points). */
    fun playerStats(records: List<GameRecord>): List<PlayerStats> {
        val chronological = records.sortedBy { it.finishedAt }
        val byName = linkedMapOf<String, MutableList<Pair<GameRecord, Int>>>()
        for (record in chronological) {
            record.players.forEachIndexed { index, player ->
                byName.getOrPut(player.name) { mutableListOf() }.add(record to index)
            }
        }
        return byName.map { (name, games) ->
            var wins = 0
            var totalPoints = 0
            var rounds = 0
            var bestRound = 0
            var bestFinal = 0
            var streak = 0
            var bestStreak = 0
            var isComputer = false
            var lastPlayed = 0L
            for ((record, index) in games) {
                val p = record.players[index]
                isComputer = p.isComputer
                val won = record.winnerIndex == index
                if (won) {
                    wins++
                    streak++
                    if (streak > bestStreak) bestStreak = streak
                } else {
                    streak = 0
                }
                totalPoints += p.roundScores.sum()
                rounds += p.roundScores.size
                bestRound = maxOf(bestRound, p.roundScores.maxOrNull() ?: 0)
                bestFinal = maxOf(bestFinal, p.finalScore)
                lastPlayed = maxOf(lastPlayed, record.finishedAt)
            }
            PlayerStats(
                name = name,
                isComputer = isComputer,
                gamesPlayed = games.size,
                wins = wins,
                losses = games.size - wins,
                totalPoints = totalPoints,
                roundsPlayed = rounds,
                bestRoundScore = bestRound,
                bestFinalScore = bestFinal,
                currentStreak = streak,
                bestStreak = bestStreak,
                lastPlayedAt = lastPlayed,
            )
        }.sortedWith(
            compareByDescending<PlayerStats> { it.wins }
                .thenByDescending { it.winRate }
                .thenByDescending { it.totalPoints }
                .thenBy { it.name },
        )
    }

    fun overall(records: List<GameRecord>): OverallStats {
        var bestScore = 0
        var bestPlayer: String? = null
        for (record in records) {
            for (p in record.players) {
                val best = p.roundScores.maxOrNull() ?: 0
                if (best > bestScore) {
                    bestScore = best
                    bestPlayer = p.name
                }
            }
        }
        return OverallStats(
            gamesPlayed = records.size,
            roundsPlayed = records.sumOf { it.roundsPlayed },
            bestRoundScore = bestScore,
            bestRoundPlayer = bestPlayer,
        )
    }
}

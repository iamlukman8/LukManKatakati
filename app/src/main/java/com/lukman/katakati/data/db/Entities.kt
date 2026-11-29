package com.lukman.katakati.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The single unfinished game that can be resumed. */
@Entity(tableName = "saved_game")
data class SavedGameEntity(
    @PrimaryKey val id: Int = SINGLE_ID,
    val stateJson: String,
    val updatedAt: Long,
    val roundNumber: Int,
    val playerNames: String,
) {
    companion object {
        const val SINGLE_ID = 1
    }
}

/** One finished game for history, scoreboard and statistics. */
@Entity(tableName = "game_records")
data class GameRecordEntity(
    @PrimaryKey val gameId: Long,
    val startedAt: Long,
    val finishedAt: Long,
    val playerCount: Int,
    val winnerIndex: Int,
    val winnerName: String,
    val roundsPlayed: Int,
    val playersJson: String,
)

/** A player profile, created the first time a name is used. */
@Entity(tableName = "player_profiles")
data class PlayerProfileEntity(
    @PrimaryKey val name: String,
    val isComputer: Boolean,
    val createdAt: Long,
    val lastPlayedAt: Long,
    val avatarColor: Int,
)

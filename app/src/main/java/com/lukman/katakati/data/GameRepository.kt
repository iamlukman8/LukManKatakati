package com.lukman.katakati.data

import com.lukman.katakati.data.db.AppDatabase
import com.lukman.katakati.data.db.GameRecordEntity
import com.lukman.katakati.data.db.PlayerProfileEntity
import com.lukman.katakati.data.db.SavedGameEntity
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerSetup
import com.lukman.katakati.game.stats.GameRecord
import com.lukman.katakati.game.stats.RecordPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

data class SavedGameInfo(
    val roundNumber: Int,
    val playerNames: String,
    val updatedAt: Long,
)

/** Single source of truth for saved games, finished-game history and player profiles. */
class GameRepository(database: AppDatabase) {
    private val savedDao = database.savedGameDao()
    private val recordDao = database.gameRecordDao()
    private val profileDao = database.playerProfileDao()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val recordPlayersSerializer = ListSerializer(RecordPlayer.serializer())

    // ---------- Saved (unfinished) game ----------

    val savedGameInfo: Flow<SavedGameInfo?> = savedDao.observe().map { entity ->
        entity?.let { SavedGameInfo(it.roundNumber, it.playerNames, it.updatedAt) }
    }

    suspend fun hasSavedGame(): Boolean = savedDao.get() != null

    suspend fun loadSavedGame(): GameState? = withContext(Dispatchers.IO) {
        val entity = savedDao.get() ?: return@withContext null
        try {
            json.decodeFromString(GameState.serializer(), entity.stateJson)
        } catch (e: Exception) {
            // Corrupt or incompatible save: discard it rather than crash.
            savedDao.clear()
            null
        }
    }

    suspend fun saveGame(state: GameState) = withContext(Dispatchers.IO) {
        if (state.phase == GamePhase.GAME_OVER) return@withContext
        savedDao.upsert(
            SavedGameEntity(
                stateJson = json.encodeToString(GameState.serializer(), state),
                updatedAt = System.currentTimeMillis(),
                roundNumber = state.roundNumber,
                playerNames = state.players.joinToString(", ") { it.name },
            ),
        )
    }

    suspend fun clearSavedGame() = withContext(Dispatchers.IO) { savedDao.clear() }

    // ---------- History ----------

    val records: Flow<List<GameRecord>> = recordDao.observeAll().map { list -> list.mapNotNull { it.toDomain() } }

    /**
     * Stores a finished game. Safe to call more than once for the same game.
     * [clearSaved] removes the resumable saved game (only for games played on this phone).
     */
    suspend fun recordFinishedGame(state: GameState, clearSaved: Boolean = true) = withContext(Dispatchers.IO) {
        val winner = state.winnerIndex ?: return@withContext
        val now = System.currentTimeMillis()
        val players = state.players.mapIndexed { i, p ->
            RecordPlayer(
                name = p.name,
                isComputer = p.isComputer,
                finalScore = p.totalScore,
                roundScores = state.rounds.map { it.points[i] },
            )
        }
        recordDao.insert(
            GameRecordEntity(
                gameId = state.gameId,
                startedAt = state.createdAt,
                finishedAt = now,
                playerCount = state.players.size,
                winnerIndex = winner,
                winnerName = state.players[winner].name,
                roundsPlayed = state.rounds.size,
                playersJson = json.encodeToString(recordPlayersSerializer, players),
            ),
        )
        state.players.forEach { touchProfile(it.name, it.isComputer, now) }
        if (clearSaved) savedDao.clear()
    }

    suspend fun deleteRecord(gameId: Long) = withContext(Dispatchers.IO) { recordDao.delete(gameId) }

    suspend fun clearHistoryAndProfiles() = withContext(Dispatchers.IO) {
        recordDao.clearAll()
        profileDao.clearAll()
    }

    private fun GameRecordEntity.toDomain(): GameRecord? = try {
        GameRecord(
            gameId = gameId,
            startedAt = startedAt,
            finishedAt = finishedAt,
            players = json.decodeFromString(recordPlayersSerializer, playersJson),
            winnerIndex = winnerIndex,
        )
    } catch (e: Exception) {
        null
    }

    // ---------- Profiles ----------

    val profiles: Flow<List<PlayerProfileEntity>> = profileDao.observeAll()

    fun profile(name: String): Flow<PlayerProfileEntity?> = profileDao.observe(name)

    suspend fun registerPlayers(setups: List<PlayerSetup>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        setups.forEach { touchProfile(it.name.trim(), it.isComputer, now) }
    }

    private suspend fun touchProfile(name: String, isComputer: Boolean, now: Long) {
        val existing = profileDao.get(name)
        if (existing == null) {
            profileDao.upsert(
                PlayerProfileEntity(
                    name = name,
                    isComputer = isComputer,
                    createdAt = now,
                    lastPlayedAt = now,
                    avatarColor = profileDao.count() % AVATAR_COLOR_COUNT,
                ),
            )
        } else {
            profileDao.upsert(existing.copy(lastPlayedAt = now, isComputer = isComputer))
        }
    }

    companion object {
        const val AVATAR_COLOR_COUNT = 8
    }
}

package com.lukman.katakati.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedGameDao {
    @Query("SELECT * FROM saved_game WHERE id = 1")
    suspend fun get(): SavedGameEntity?

    @Query("SELECT * FROM saved_game WHERE id = 1")
    fun observe(): Flow<SavedGameEntity?>

    @Upsert
    suspend fun upsert(entity: SavedGameEntity)

    @Query("DELETE FROM saved_game")
    suspend fun clear()
}

@Dao
interface GameRecordDao {
    @Query("SELECT * FROM game_records ORDER BY finishedAt DESC")
    fun observeAll(): Flow<List<GameRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: GameRecordEntity)

    @Query("DELETE FROM game_records WHERE gameId = :gameId")
    suspend fun delete(gameId: Long)

    @Query("DELETE FROM game_records")
    suspend fun clearAll()
}

@Dao
interface PlayerProfileDao {
    @Query("SELECT * FROM player_profiles ORDER BY lastPlayedAt DESC")
    fun observeAll(): Flow<List<PlayerProfileEntity>>

    @Query("SELECT * FROM player_profiles WHERE name = :name LIMIT 1")
    suspend fun get(name: String): PlayerProfileEntity?

    @Query("SELECT * FROM player_profiles WHERE name = :name LIMIT 1")
    fun observe(name: String): Flow<PlayerProfileEntity?>

    @Query("SELECT COUNT(*) FROM player_profiles")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(entity: PlayerProfileEntity)

    @Query("DELETE FROM player_profiles")
    suspend fun clearAll()
}

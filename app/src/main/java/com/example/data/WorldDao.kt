package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorldDao {
    @Query("SELECT * FROM saved_worlds ORDER BY timestamp DESC")
    fun getAllWorlds(): Flow<List<WorldEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorld(world: WorldEntity): Long

    @Query("DELETE FROM saved_worlds WHERE id = :id")
    suspend fun deleteWorldById(id: Int): Int

    @Delete
    suspend fun deleteWorld(world: WorldEntity): Int
}

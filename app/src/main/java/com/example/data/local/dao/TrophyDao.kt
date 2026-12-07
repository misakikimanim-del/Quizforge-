package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.TrophyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrophyDao {
    @Query("SELECT * FROM trophies ORDER BY isUnlocked DESC, targetValue ASC")
    fun getAllTrophiesFlow(): Flow<List<TrophyEntity>>

    @Query("SELECT * FROM trophies ORDER BY isUnlocked DESC, targetValue ASC")
    suspend fun getAllTrophies(): List<TrophyEntity>

    @Query("SELECT * FROM trophies WHERE isUnlocked = 1")
    suspend fun getUnlockedTrophies(): List<TrophyEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrophies(trophies: List<TrophyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrophies(trophies: List<TrophyEntity>)

    @Update
    suspend fun updateTrophy(trophy: TrophyEntity)

    @Update
    suspend fun updateTrophies(trophies: List<TrophyEntity>)

    @Query("DELETE FROM trophies")
    suspend fun deleteAllTrophies()
}

package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entities.DailyStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyStatDao {
    @Query("SELECT * FROM daily_stats WHERE dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getStatForDay(dateEpochDay: Long): DailyStatEntity?

    @Query("SELECT * FROM daily_stats WHERE dateEpochDay = :dateEpochDay LIMIT 1")
    fun getStatForDayFlow(dateEpochDay: Long): Flow<DailyStatEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStat(stat: DailyStatEntity)

    @Query("SELECT * FROM daily_stats ORDER BY dateEpochDay DESC")
    fun getAllStatsFlow(): Flow<List<DailyStatEntity>>

    @Query("SELECT * FROM daily_stats ORDER BY dateEpochDay DESC")
    suspend fun getAllStats(): List<DailyStatEntity>

    @Query("DELETE FROM daily_stats")
    suspend fun deleteAllStats()
}

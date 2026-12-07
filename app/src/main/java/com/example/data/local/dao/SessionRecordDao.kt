package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entities.SessionRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionRecordDao {
    @Query("SELECT * FROM session_records ORDER BY startTimestamp DESC")
    fun getAllSessionsFlow(): Flow<List<SessionRecordEntity>>

    @Query("SELECT * FROM session_records ORDER BY startTimestamp DESC")
    suspend fun getAllSessions(): List<SessionRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionRecordEntity): Long

    @Query("DELETE FROM session_records")
    suspend fun deleteAllSessions()

    @Query("SELECT COUNT(*) FROM session_records")
    suspend fun getTotalSessionsCount(): Int
}

package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationDraftEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.models.StationWithConcepts
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {

    @Transaction
    @Query("SELECT * FROM stations ORDER BY level ASC, title ASC")
    fun getAllStationsWithConceptsFlow(): Flow<List<StationWithConcepts>>

    @Transaction
    @Query("SELECT * FROM stations ORDER BY level ASC, title ASC")
    suspend fun getAllStationsWithConcepts(): List<StationWithConcepts>

    @Transaction
    @Query("SELECT * FROM stations WHERE caseId = :caseId LIMIT 1")
    suspend fun getStationWithConcepts(caseId: String): StationWithConcepts?

    @Query("SELECT * FROM stations")
    suspend fun getAllStations(): List<StationEntity>

    @Query("SELECT * FROM stations WHERE caseId = :caseId LIMIT 1")
    suspend fun getStationById(caseId: String): StationEntity?

    @Query("SELECT * FROM station_concepts")
    suspend fun getAllConcepts(): List<StationConceptEntity>

    @Query("SELECT * FROM station_concepts WHERE caseId = :caseId ORDER BY seq ASC, id ASC")
    suspend fun getConceptsForStation(caseId: String): List<StationConceptEntity>

    // Never use REPLACE on StationEntity because CASCADE would drop attempts & drafts
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStationIgnore(station: StationEntity): Long

    @Update
    suspend fun updateStation(station: StationEntity)

    @Query("DELETE FROM stations WHERE caseId = :caseId")
    suspend fun deleteStationById(caseId: String)

    @Query("DELETE FROM stations")
    suspend fun deleteAllStations()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConcepts(concepts: List<StationConceptEntity>)

    @Query("DELETE FROM station_concepts WHERE caseId = :caseId")
    suspend fun deleteConceptsForStation(caseId: String)

    @Query("SELECT * FROM station_attempts ORDER BY completedAt DESC")
    fun getAllAttemptsFlow(): Flow<List<StationAttemptEntity>>

    @Query("SELECT * FROM station_attempts ORDER BY completedAt DESC")
    suspend fun getAllAttempts(): List<StationAttemptEntity>

    @Query("SELECT * FROM station_attempts WHERE caseId = :caseId ORDER BY completedAt DESC")
    suspend fun getAttemptsForStation(caseId: String): List<StationAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: StationAttemptEntity): Long

    @Query("DELETE FROM station_attempts")
    suspend fun deleteAllAttempts()

    @Query("SELECT * FROM station_drafts ORDER BY updatedAt DESC")
    fun getAllDraftsFlow(): Flow<List<StationDraftEntity>>

    @Query("SELECT * FROM station_drafts WHERE caseId = :caseId LIMIT 1")
    suspend fun getDraftForStation(caseId: String): StationDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: StationDraftEntity)

    @Query("DELETE FROM station_drafts WHERE caseId = :caseId")
    suspend fun deleteDraftForStation(caseId: String)

    @Query("DELETE FROM station_drafts")
    suspend fun deleteAllDrafts()
}

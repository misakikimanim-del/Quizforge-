package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.StationFolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StationFolderDao {
    @Query("SELECT * FROM station_folders ORDER BY updatedAt DESC")
    fun getAllStationFoldersFlow(): Flow<List<StationFolderEntity>>

    @Query("SELECT * FROM station_folders ORDER BY updatedAt DESC")
    suspend fun getAllStationFolders(): List<StationFolderEntity>

    @Query("SELECT * FROM station_folders WHERE id = :id LIMIT 1")
    suspend fun getStationFolderById(id: Long): StationFolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStationFolder(folder: StationFolderEntity): Long

    @Update
    suspend fun updateStationFolder(folder: StationFolderEntity)

    @Delete
    suspend fun deleteStationFolder(folder: StationFolderEntity)

    @Query("DELETE FROM station_folders")
    suspend fun deleteAllStationFolders()
}

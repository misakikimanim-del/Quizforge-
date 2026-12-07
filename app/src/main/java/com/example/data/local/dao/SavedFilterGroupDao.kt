package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entities.SavedFilterGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedFilterGroupDao {
    @Query("SELECT * FROM saved_filter_groups ORDER BY createdAt DESC")
    fun getAllFilterGroupsFlow(): Flow<List<SavedFilterGroupEntity>>

    @Query("SELECT * FROM saved_filter_groups ORDER BY createdAt DESC")
    suspend fun getAllFilterGroups(): List<SavedFilterGroupEntity>

    @Query("SELECT * FROM saved_filter_groups WHERE scope = :scope ORDER BY createdAt DESC")
    fun getFilterGroupsByScopeFlow(scope: String): Flow<List<SavedFilterGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFilterGroup(group: SavedFilterGroupEntity): Long

    @Query("DELETE FROM saved_filter_groups WHERE id = :id")
    suspend fun deleteFilterGroupById(id: Long)

    @Query("DELETE FROM saved_filter_groups")
    suspend fun deleteAllFilterGroups()
}

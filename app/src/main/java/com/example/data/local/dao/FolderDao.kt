package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY updatedAt DESC")
    fun getAllFoldersFlow(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY updatedAt DESC")
    suspend fun getAllFolders(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getFolderById(id: Long): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    @Query("DELETE FROM folders")
    suspend fun deleteAllFolders()

    @Query("DELETE FROM folder_deck_cross_ref")
    suspend fun deleteAllFolderDeckCrossRefs()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addDeckToFolder(crossRef: FolderDeckCrossRef)

    @Query("DELETE FROM folder_deck_cross_ref WHERE folderId = :folderId AND deckId = :deckId")
    suspend fun removeDeckFromFolder(folderId: Long, deckId: Long)

    @Query("SELECT * FROM folder_deck_cross_ref")
    fun getAllFolderDeckCrossRefsFlow(): Flow<List<FolderDeckCrossRef>>

    @Query("SELECT * FROM folder_deck_cross_ref")
    suspend fun getAllFolderDeckCrossRefs(): List<FolderDeckCrossRef>

    @Query("""
        SELECT d.* FROM decks d
        INNER JOIN folder_deck_cross_ref fdc ON d.id = fdc.deckId
        WHERE fdc.folderId = :folderId
        ORDER BY d.updatedAt DESC
    """)
    fun getDecksForFolderFlow(folderId: Long): Flow<List<DeckEntity>>

    @Query("""
        SELECT d.* FROM decks d
        INNER JOIN folder_deck_cross_ref fdc ON d.id = fdc.deckId
        WHERE fdc.folderId = :folderId
    """)
    suspend fun getDecksForFolder(folderId: Long): List<DeckEntity>

    @Query("""
        SELECT f.* FROM folders f
        INNER JOIN folder_deck_cross_ref fdc ON f.id = fdc.folderId
        WHERE fdc.deckId = :deckId
    """)
    suspend fun getFoldersForDeck(deckId: Long): List<FolderEntity>
}

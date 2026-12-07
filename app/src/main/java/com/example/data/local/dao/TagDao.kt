package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entities.CardTagCrossRef
import com.example.data.local.entities.DeckTagCrossRef
import com.example.data.local.entities.FolderTagCrossRef
import com.example.data.local.entities.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTagsFlow(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getTagByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagToCard(crossRef: CardTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagToDeck(crossRef: DeckTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagToFolder(crossRef: FolderTagCrossRef)

    @Query("DELETE FROM card_tags WHERE cardId = :cardId AND tagId = :tagId")
    suspend fun removeTagFromCard(cardId: Long, tagId: Long)

    @Query("DELETE FROM deck_tags WHERE deckId = :deckId AND tagId = :tagId")
    suspend fun removeTagFromDeck(deckId: Long, tagId: Long)

    @Query("DELETE FROM folder_tags WHERE folderId = :folderId AND tagId = :tagId")
    suspend fun removeTagFromFolder(folderId: Long, tagId: Long)

    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN card_tags ct ON t.id = ct.tagId
        WHERE ct.cardId = :cardId
    """)
    suspend fun getDirectTagsForCard(cardId: Long): List<TagEntity>

    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN deck_tags dt ON t.id = dt.tagId
        WHERE dt.deckId = :deckId
    """)
    suspend fun getTagsForDeck(deckId: Long): List<TagEntity>

    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN deck_tags dt ON t.id = dt.tagId
        WHERE dt.deckId = :deckId
    """)
    fun getTagsForDeckFlow(deckId: Long): Flow<List<TagEntity>>

    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN folder_tags ft ON t.id = ft.tagId
        WHERE ft.folderId = :folderId
    """)
    suspend fun getTagsForFolder(folderId: Long): List<TagEntity>

    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN folder_tags ft ON t.id = ft.tagId
        WHERE ft.folderId = :folderId
    """)
    fun getTagsForFolderFlow(folderId: Long): Flow<List<TagEntity>>

    @Query("SELECT tagId FROM card_tags WHERE cardId = :cardId")
    suspend fun getTagIdsForCard(cardId: Long): List<Long>

    @Query("SELECT tagId FROM deck_tags WHERE deckId = :deckId")
    suspend fun getTagIdsForDeck(deckId: Long): List<Long>

    @Query("SELECT tagId FROM folder_tags WHERE folderId = :folderId")
    suspend fun getTagIdsForFolder(folderId: Long): List<Long>

    @Query("SELECT * FROM card_tags")
    suspend fun getAllCardTagCrossRefs(): List<CardTagCrossRef>

    @Query("SELECT * FROM deck_tags")
    suspend fun getAllDeckTagCrossRefs(): List<DeckTagCrossRef>

    @Query("SELECT * FROM folder_tags")
    suspend fun getAllFolderTagCrossRefs(): List<FolderTagCrossRef>

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()
}

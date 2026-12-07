package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entities.CardEntity
import com.example.data.local.models.CardWithOptions
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Transaction
    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY id ASC")
    fun getCardsWithOptionsForDeckFlow(deckId: Long): Flow<List<CardWithOptions>>

    @Transaction
    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY id ASC")
    suspend fun getCardsWithOptionsForDeck(deckId: Long): List<CardWithOptions>

    @Transaction
    @Query("SELECT * FROM cards WHERE deckId IN (:deckIds)")
    suspend fun getCardsWithOptionsForDecks(deckIds: List<Long>): List<CardWithOptions>

    @Transaction
    @Query("SELECT * FROM cards")
    fun getAllCardsWithOptionsFlow(): Flow<List<CardWithOptions>>

    @Transaction
    @Query("SELECT * FROM cards")
    suspend fun getAllCardsWithOptions(): List<CardWithOptions>

    @Transaction
    @Query("SELECT * FROM cards WHERE id = :cardId LIMIT 1")
    suspend fun getCardWithOptions(cardId: Long): CardWithOptions?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardEntity): Long

    @Update
    suspend fun updateCard(card: CardEntity)

    @Delete
    suspend fun deleteCard(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :cardId")
    suspend fun deleteCardById(cardId: Long)

    @Query("UPDATE cards SET deckId = :targetDeckId, updatedAt = :updatedAt WHERE deckId = :sourceDeckId")
    suspend fun moveAllCardsToDeck(sourceDeckId: Long, targetDeckId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cards SET deckId = :targetDeckId, updatedAt = :updatedAt WHERE id IN (:cardIds)")
    suspend fun moveCardsToDeck(cardIds: List<Long>, targetDeckId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cards SET deckId = :targetDeckId, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun moveCardToDeck(cardId: Long, targetDeckId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cards SET isSuspended = :suspended, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun setCardSuspended(cardId: Long, suspended: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cards SET isFlagged = :flagged, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun setCardFlagged(cardId: Long, flagged: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cards SET isLeech = 0, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun clearLeechFlag(cardId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("""
        UPDATE cards
        SET queueState = 0,
            dueTimestamp = 0,
            dueStudyDay = 0,
            intervalDays = 0,
            learningStepIndex = 0,
            isSuspended = 0,
            isLeech = 0,
            updatedAt = :updatedAt
        WHERE deckId = :deckId
    """)
    suspend fun resetCardsInDeck(deckId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM cards")
    suspend fun deleteAllCards()

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun getCardCount(): Int

    @Query("SELECT COUNT(*) FROM cards WHERE deckId = :deckId")
    suspend fun getCardCountForDeck(deckId: Long): Int

    @Query("SELECT deckId, COUNT(*) as cardCount FROM cards GROUP BY deckId")
    fun getDeckCardCountsFlow(): Flow<List<DeckCardCount>>
}

data class DeckCardCount(
    val deckId: Long,
    val cardCount: Int
)

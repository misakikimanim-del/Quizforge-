package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.OptionEntity

@Dao
interface OptionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOptions(options: List<OptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOption(option: OptionEntity): Long

    @Update
    suspend fun updateOption(option: OptionEntity)

    @Update
    suspend fun updateOptions(options: List<OptionEntity>)

    @Query("DELETE FROM options WHERE cardId = :cardId")
    suspend fun deleteOptionsForCard(cardId: Long)

    @Query("""
        UPDATE options
        SET stability = 0.0,
            difficulty = 0.0,
            dueDate = :dueDate,
            lastReview = NULL,
            reps = 0,
            lapses = 0,
            state = 0
        WHERE cardId IN (SELECT id FROM cards WHERE deckId = :deckId)
    """)
    suspend fun resetOptionsForDeck(deckId: Long, dueDate: Long = System.currentTimeMillis())

    @Query("SELECT * FROM options WHERE cardId = :cardId ORDER BY optionIndex ASC")
    suspend fun getOptionsForCard(cardId: Long): List<OptionEntity>
}

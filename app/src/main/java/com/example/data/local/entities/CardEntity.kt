package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val question: String,
    val type: String, // "single" or "multi"
    val explanation: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Anki-style card scheduling fields (Room v4)
    val queueState: Int = QUEUE_NEW, // 0=NEW, 1=LEARNING, 2=REVIEW, 3=RELEARNING
    val dueTimestamp: Long = 0L,
    val dueStudyDay: Long = 0L,
    val intervalDays: Int = 0,
    val learningStepIndex: Int = 0,
    val isSuspended: Boolean = false,
    val isLeech: Boolean = false,
    val isFlagged: Boolean = false,
    val recentOutcomes: String = ""
) {
    companion object {
        const val QUEUE_NEW = 0
        const val QUEUE_LEARNING = 1
        const val QUEUE_REVIEW = 2
        const val QUEUE_RELEARNING = 3
    }
}

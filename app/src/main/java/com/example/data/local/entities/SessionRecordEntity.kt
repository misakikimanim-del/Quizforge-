package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session_records")
data class SessionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimestamp: Long = System.currentTimeMillis(),
    val endTimestamp: Long = System.currentTimeMillis(),
    val sourceType: String, // "DECK", "FOLDER", "RANDOM"
    val sourceName: String,
    val questionsAttempted: Int,
    val questionsCorrect: Int,
    val questionsWrong: Int,
    val xpGained: Int
)

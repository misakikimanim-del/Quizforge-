package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val dateEpochDay: Long,
    val questionsCompleted: Int = 0,
    val xpEarned: Int = 0,
    val newCardsStudied: Int = 0,
    val reviewsCompleted: Int = 0,
    val reviewedCorrect: Int = 0,
    val lapsesCount: Int = 0
)

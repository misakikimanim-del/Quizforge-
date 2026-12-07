package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trophies")
data class TrophyEntity(
    @PrimaryKey val id: String,
    val code: String,
    val title: String,
    val description: String,
    val category: String, // "DAILY_STREAK", "CORRECT_STREAK", "LEVEL", "DAILY_QUESTIONS"
    val tier: String,     // "BRONZE", "SILVER", "GOLD", "PLATINUM"
    val targetValue: Int,
    val currentValue: Int = 0,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long? = null
)

package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Long = 0L,
    val currentLevel: Int = 1,
    val dailyStreak: Int = 0,
    val longestDailyStreak: Int = 0,
    val currentCorrectStreak: Int = 0,
    val highestCorrectStreak: Int = 0,
    val lastActiveEpochDay: Long = 0L,
    val totalQuestionsAnswered: Int = 0,
    val totalCorrectQuestions: Int = 0,
    val totalWrongQuestions: Int = 0,
    val totalStudySessions: Int = 0
)

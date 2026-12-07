package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val caseId: String,
    val title: String,
    val stationType: String, // Emergency, History, Exam, Data, Communication, Procedure, Presentation
    val level: Int = 1, // 1..4
    val topicGroup: String = "",
    val stem: String,
    val candidateInstructions: String,
    val timeLimitMin: Int = 5,
    val modelAnswer: String,
    val source: String = "",
    val verified: Boolean = true,
    val twistText: String? = null,
    val twistTimeSec: Int = 150,
    val guidedHint: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // FSRS / Anki station scheduling state
    val queueState: Int = CardEntity.QUEUE_NEW,
    val dueTimestamp: Long = 0L,
    val dueStudyDay: Long = 0L,
    val intervalDays: Int = 0,
    val learningStepIndex: Int = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val lastReview: Long? = null,
    val folderId: Long? = null,
    val tags: String = "",
    val isPaused: Boolean = false,
    val resumeOnEpochDay: Long? = null
)

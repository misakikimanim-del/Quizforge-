package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "station_attempts",
    foreignKeys = [
        ForeignKey(
            entity = StationEntity::class,
            parentColumns = ["caseId"],
            childColumns = ["caseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("caseId"), Index("completedAt")]
)
data class StationAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caseId: String,
    val stationTitle: String,
    val stationType: String,
    val topicGroup: String,
    val contentLevel: Int,
    val supportMode: String, // GUIDED, STANDARD, EXAM, PRESSURE
    val confirmedScorePercent: Int,
    val band: String, // PASS, BORDERLINE, FAIL
    val criticalMissedCount: Int,
    val cappedByCritical: Boolean,
    val rating: String, // AGAIN, HARD, GOOD, EASY
    val sectionScoresJson: String,
    val confirmedFoundIdsJson: String,
    val confirmedMissedIdsJson: String,
    val confirmedUnsureIdsJson: String,
    val userAnswerSectionsJson: String,
    val createdMissCardIdsJson: String = "[]",
    val elapsedSeconds: Int,
    val completedAt: Long = System.currentTimeMillis()
)

package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "station_drafts",
    foreignKeys = [
        ForeignKey(
            entity = StationEntity::class,
            parentColumns = ["caseId"],
            childColumns = ["caseId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class StationDraftEntity(
    @PrimaryKey val caseId: String,
    val supportMode: String,
    val stage: String,
    val sectionAnswersJson: String,
    val remainingSeconds: Int,
    val twistTriggered: Boolean = false,
    val lockedByTimeout: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

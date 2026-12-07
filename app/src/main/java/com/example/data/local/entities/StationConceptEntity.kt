package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "station_concepts",
    foreignKeys = [
        ForeignKey(
            entity = StationEntity::class,
            parentColumns = ["caseId"],
            childColumns = ["caseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("caseId"),
        Index(value = ["caseId", "conceptId"], unique = true)
    ]
)
data class StationConceptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caseId: String,
    val conceptId: String,
    val seq: Int = 0,
    val section: String,
    val concept: String,
    val synonyms: String = "",
    val critical: Boolean = false,
    val negationProne: Boolean = false,
    val value: String = "",
    val whyItMatters: String = "",
    val commonMistake: String = "",
    val alternatives: String = "",
    val linkedNodeId: String = ""
)

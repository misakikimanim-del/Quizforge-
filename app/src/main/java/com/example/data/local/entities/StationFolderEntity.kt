package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "station_folders")
data class StationFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "#0EA5E9",
    val parentId: Long? = null,
    val inheritParentColor: Boolean = true,
    val isPaused: Boolean = false,
    val resumeOnEpochDay: Long? = null,
    val examDateEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

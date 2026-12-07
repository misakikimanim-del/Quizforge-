package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_filter_groups")
data class SavedFilterGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scope: String, // SCOPE_LIBRARY or SCOPE_STATIONS
    val name: String,
    val folderId: Long? = null,
    val typeFilters: String = "",
    val levelFilters: String = "",
    val tagFilters: String = "",
    val matchAllTags: Boolean = false,
    val dueOnly: Boolean = false,
    val verifiedOnly: Boolean = false,
    val query: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SCOPE_LIBRARY = "LIBRARY"
        const val SCOPE_STATIONS = "STATIONS"
    }
}

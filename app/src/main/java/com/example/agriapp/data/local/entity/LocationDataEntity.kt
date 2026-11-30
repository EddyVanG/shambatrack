package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
@Entity(
    tableName = "location_data",
    indices = [Index("userId"), Index("syncStatus")]
)
@Serializable
data class LocationDataEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val latitude: Double,
    val longitude: Double,
    val regionName: String,                  // "Kiambu", "Nakuru", etc.
    val county: String? = null,
    val lastUpdated: Long = System.currentTimeMillis(),
    val isManual: Boolean = false,           // true if user picked manually

    // Sync
    val remoteId: String? = null,
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)
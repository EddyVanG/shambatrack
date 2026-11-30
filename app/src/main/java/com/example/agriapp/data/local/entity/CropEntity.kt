package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "crops")
data class CropEntity(
    @PrimaryKey val id: String,               // crop_potatoes, etc.
    val name: String,                         // "Potatoes"
    val type: String,                         // "tuber" | "fruit" | "root" | "bulb"
    val growingDays: Int,                     // days from planting to harvest
    val idealTempMin: Double,
    val idealTempMax: Double,
    val idealRainfallMin: Double,             // mm per season
    val idealRainfallMax: Double,
    val soilPhMin: Double,
    val soilPhMax: Double,
    val spacing: String,                      // "30cm x 60cm"
    val seedRate: String,                     // "20 kg/acre"
    val imageResName: String? = null,         // drawable name

    // Sync
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.SYNCED.name,  // admin-owned = always SYNCED locally
    val isDeleted: Boolean = false
)
package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "price_forecasts",
    foreignKeys = [
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["cropId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("cropId"),
        Index(value = ["cropId", "targetYear", "targetMonth"], unique = true)
    ]
)
data class PriceForecastEntity(
    @PrimaryKey val id: String,
    val cropId: String,
    val targetYear: Int,
    val targetMonth: Int,
    val predictedPrice: Double,
    val confidenceLower: Double,
    val confidenceUpper: Double,
    val trend: String,                       // "UP" | "DOWN" | "STABLE"
    val confidenceLevel: String,             // "LOW" | "MEDIUM" | "HIGH"
    val region: String? = null,
    val modelVersion: String? = null,
    val generatedAt: Long = System.currentTimeMillis(),

    // Sync
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.SYNCED.name,
    val isDeleted: Boolean = false
)
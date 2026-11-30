package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "market_prices",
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
        Index(value = ["cropId", "year", "month"], unique = true)
    ]
)
data class MarketPriceEntity(
    @PrimaryKey val id: String,
    val cropId: String,
    val year: Int,
    val month: Int,                          // 1..12
    val averagePrice: Double,                // KES per kg
    val region: String? = null,              // null = national
    val source: String? = null,              // "KAMIS" | "FEWS NET"
    val priceType: String = "HISTORICAL",    // NEW: HISTORICAL or PREDICTED

    // Sync
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.SYNCED.name,
    val isDeleted: Boolean = false
)
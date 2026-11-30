package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
@Entity(
    tableName = "sales",
    foreignKeys = [
        ForeignKey(
            entity = UserCropEntity::class,
            parentColumns = ["id"],
            childColumns = ["userCropId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("userCropId"),
        Index("date"),
        Index("syncStatus")
    ]
)
@Serializable
data class SaleEntity(
    @PrimaryKey val id: String,
    val userCropId: String,
    val quantity: Double,                     // kg
    val unit: String,                         // "kg" | "bunch" | "bag"
    val pricePerUnit: Double,                 // KES per unit
    val totalAmount: Double,                  // quantity * pricePerUnit
    val date: Long,
    val buyer: String? = null,
    val notes: String? = null,

    // Sync
    val remoteId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val deviceId: String? = null
)
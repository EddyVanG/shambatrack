package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
@Entity(
    tableName = "user_crops",
    foreignKeys = [
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["cropId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("cropId"),
        Index("userId"),
        Index("syncStatus")
    ]
)
@Serializable
data class UserCropEntity(
    @PrimaryKey val id: String,               // UUID
    val cropId: String,                        // FK -> crops.id
    val userId: String,                        // Supabase auth user id (email or uid)
    val displayName: String,                   // "Tomatoes Plot A"
    val startDate: Long,                       // epoch millis
    val expectedHarvestDate: Long,             // computed = startDate + crop.growingDays
    val status: String,                        // ACTIVE | HARVESTED | ARCHIVED
    val notes: String? = null,

    // Sync
    val remoteId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val deviceId: String? = null
)